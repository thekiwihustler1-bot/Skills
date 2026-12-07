// The HTTP + WebSocket API that iPhones and Android phones talk to.
//
// Every phone in a session holds a bearer token for its member. Changes are
// broadcast to the session's open WebSockets as a fresh snapshot, and sent as
// push notifications to phones that registered a push token.

import { createServer as createHttpServer, type IncomingMessage, type Server, type ServerResponse } from 'node:http';
import { WebSocketServer, type WebSocket } from 'ws';
import { z, ZodError } from 'zod';
import { LogPushSender, pushMessagesFor, type PushSender } from './push.js';
import * as rules from './session.js';
import { SessionError, type Session, type SessionEvent } from './session.js';
import { SessionStore } from './store.js';

const MAX_BODY_BYTES = 16 * 1024;
const JOIN_ATTEMPTS_PER_MINUTE = 20;
const HEARTBEAT_MS = 30_000;

const personName = z.string().trim().min(1).max(40);
const you = z.object({
  name: personName,
  platform: z.enum(['ios', 'android']),
  pushToken: z.string().min(1).max(512).optional(),
});

const schemas = {
  create: z.object({
    name: personName,
    mode: z.enum(['social', 'custom']).optional(),
    autoReleaseMinutes: z.number().int().min(15).max(24 * 60).nullable().optional(),
    emergencyUnlock: z.boolean().optional(),
    game: z.object({ stake: z.string().trim().max(40).optional() }).nullable().optional(),
    you,
  }),
  join: z.object({ code: z.string().regex(/^\d{6}$/, 'Codes are 6 digits.'), you }),
  apps: z.object({ appCount: z.number().int().min(1).max(500) }),
  lockState: z.object({ state: z.enum(['on', 'off']) }),
  nudge: z.object({ memberIds: z.array(z.string()).max(rules.MAX_MEMBERS).optional() }),
  notYet: z.object({ minutes: z.number().int().min(1).max(120).nullable().optional() }),
  push: z.object({ pushToken: z.string().min(1).max(512) }),
};

export interface ServerOptions {
  store?: SessionStore;
  push?: PushSender;
  now?: () => number;
  /** Use the first X-Forwarded-For address as the caller's IP (only behind a proxy you trust). */
  trustProxy?: boolean;
}

export interface LockstepServer {
  server: Server;
  store: SessionStore;
  /** Runs safety auto-releases and clean-up. Call it every 30 seconds or so. */
  tick(): void;
  close(): Promise<void>;
}

export function createServer(options: ServerOptions = {}): LockstepServer {
  const store = options.store ?? new SessionStore();
  const pushSender = options.push ?? new LogPushSender();
  const now = options.now ?? Date.now;
  const sockets = new Map<string, Set<{ ws: WebSocket; memberId: string; alive: boolean }>>();
  const joinAttempts = new Map<string, { count: number; resetAt: number }>();

  const view = (s: Session) => ({ ...structuredClone(s), autoReleaseAt: rules.autoReleaseAt(s), serverTime: now() });

  function publish(s: Session, events: SessionEvent[]): void {
    store.updated(s);
    const payload = JSON.stringify({ type: 'snapshot', session: view(s), events });
    for (const client of sockets.get(s.id) ?? []) client.ws.send(payload);
    for (const event of events) {
      for (const { memberId, message } of pushMessagesFor(s, event)) {
        const target = store.pushTarget(memberId);
        if (target) pushSender.send(target, message).catch((err) => console.error('push failed', err));
      }
    }
  }

  function ipOf(req: IncomingMessage): string {
    const forwarded = req.headers['x-forwarded-for'];
    if (options.trustProxy && typeof forwarded === 'string') return forwarded.split(',')[0]!.trim();
    return req.socket.remoteAddress ?? 'unknown';
  }

  function limitJoins(ip: string): void {
    const t = now();
    const entry = joinAttempts.get(ip);
    if (!entry || entry.resetAt <= t) {
      joinAttempts.set(ip, { count: 1, resetAt: t + 60_000 });
      return;
    }
    entry.count += 1;
    if (entry.count > JOIN_ATTEMPTS_PER_MINUTE) {
      throw new SessionError('too_many_attempts', 'Too many join attempts. Wait a minute and try again.', 429);
    }
  }

  function authenticate(req: IncomingMessage, sessionId: string) {
    const header = req.headers.authorization ?? '';
    const token = header.startsWith('Bearer ') ? header.slice(7) : '';
    const auth = token ? store.authenticate(token) : undefined;
    if (!auth || auth.session.id !== sessionId) throw new SessionError('unauthorized', 'Sign in to this session first.', 401);
    return auth;
  }

  async function route(req: IncomingMessage, res: ServerResponse): Promise<void> {
    const url = new URL(req.url ?? '/', 'http://localhost');
    const parts = url.pathname.split('/').filter(Boolean);
    const method = req.method ?? 'GET';

    if (method === 'GET' && url.pathname === '/health') return send(res, 200, { ok: true });

    if (method === 'POST' && url.pathname === '/sessions') {
      const body = schemas.create.parse(await readJson(req));
      const { session, host } = rules.createSession(
        { ...body, host: { name: body.you.name, platform: body.you.platform } },
        store.newCode(),
        now(),
      );
      store.add(session);
      if (body.you.pushToken) store.setPushTarget(host.id, { platform: host.platform, token: body.you.pushToken });
      return send(res, 201, { session: view(session), you: host, token: store.issueToken(session.id, host.id) });
    }

    if (method === 'POST' && url.pathname === '/sessions/join') {
      limitJoins(ipOf(req));
      const body = schemas.join.parse(await readJson(req));
      const session = store.byCode(body.code);
      if (!session) throw new SessionError('code_not_found', 'No session is waiting with that code.', 404);
      const { member, events } = rules.joinSession(session, { name: body.you.name, platform: body.you.platform }, now());
      if (body.you.pushToken) store.setPushTarget(member.id, { platform: member.platform, token: body.you.pushToken });
      publish(session, events);
      return send(res, 201, { session: view(session), you: member, token: store.issueToken(session.id, member.id) });
    }

    if (parts[0] === 'sessions' && parts[1] && parts.length <= 3) {
      const { session: s, memberId } = authenticate(req, parts[1]);
      const action = parts[2];

      if (method === 'GET' && !action) return send(res, 200, { session: view(s) });
      if (method === 'GET' && action === 'recap') return send(res, 200, { recap: rules.recap(s) });

      if (method === 'POST' && action) {
        const body = await readJson(req);
        const t = now();
        let events: SessionEvent[];
        switch (action) {
          case 'apps':
            events = rules.confirmApps(s, memberId, schemas.apps.parse(body).appCount);
            break;
          case 'leave':
            events = rules.leaveSession(s, memberId, t);
            break;
          case 'lock':
            events = rules.lockSession(s, memberId, t);
            break;
          case 'release':
            events = rules.releaseMember(s, memberId, t);
            break;
          case 'take-back':
            events = rules.takeBackRelease(s, memberId);
            break;
          case 'emergency-unlock':
            events = rules.emergencyUnlock(s, memberId, t);
            break;
          case 'lock-state':
            events = rules.reportLock(s, memberId, schemas.lockState.parse(body).state, t);
            break;
          case 'blocked-open':
            rules.recordBlockedOpen(s, memberId);
            events = [];
            break;
          case 'nudge':
            events = rules.nudge(s, memberId, schemas.nudge.parse(body).memberIds);
            break;
          case 'not-yet':
            events = rules.notYet(s, memberId, schemas.notYet.parse(body).minutes ?? null);
            break;
          case 'push-token': {
            const me = rules.getMember(s, memberId);
            store.setPushTarget(memberId, { platform: me.platform, token: schemas.push.parse(body).pushToken });
            events = [];
            break;
          }
          default:
            throw new SessionError('not_found', 'Unknown action.', 404);
        }
        if (events.length > 0) publish(s, events);
        return send(res, 200, { session: view(s), events });
      }
    }

    throw new SessionError('not_found', 'Not found.', 404);
  }

  const server = createHttpServer((req, res) => {
    route(req, res).catch((err: unknown) => {
      if (err instanceof SessionError) return send(res, err.status, { error: { code: err.code, message: err.message } });
      if (err instanceof ZodError) {
        const message = err.issues.map((i) => `${i.path.join('.') || 'body'}: ${i.message}`).join('; ');
        return send(res, 400, { error: { code: 'invalid_request', message } });
      }
      console.error(err);
      send(res, 500, { error: { code: 'server_error', message: 'Something went wrong.' } });
    });
  });

  // Live updates: GET /sessions/:id/live with the same bearer token.
  const wss = new WebSocketServer({ noServer: true });
  server.on('upgrade', (req, socket, head) => {
    try {
      const parts = new URL(req.url ?? '/', 'http://localhost').pathname.split('/').filter(Boolean);
      if (parts.length !== 3 || parts[0] !== 'sessions' || parts[2] !== 'live') throw new SessionError('not_found', '', 404);
      const { session, memberId } = authenticate(req, parts[1]!);
      wss.handleUpgrade(req, socket, head, (ws) => {
        const client = { ws, memberId, alive: true };
        const set = sockets.get(session.id) ?? new Set();
        set.add(client);
        sockets.set(session.id, set);
        ws.on('pong', () => (client.alive = true));
        ws.on('close', () => set.delete(client));
        ws.send(JSON.stringify({ type: 'snapshot', session: view(session), events: [] }));
      });
    } catch (err) {
      const status = err instanceof SessionError ? err.status : 400;
      socket.write(`HTTP/1.1 ${status} ${status === 401 ? 'Unauthorized' : 'Bad Request'}\r\nConnection: close\r\n\r\n`);
      socket.destroy();
    }
  });

  const heartbeat = setInterval(() => {
    for (const set of sockets.values()) {
      for (const client of set) {
        if (!client.alive) {
          client.ws.terminate();
          set.delete(client);
          continue;
        }
        client.alive = false;
        client.ws.ping();
      }
    }
  }, HEARTBEAT_MS);
  heartbeat.unref();

  function tick(): void {
    const t = now();
    for (const s of store.locked()) {
      const events = rules.tick(s, t);
      if (events.length > 0) publish(s, events);
    }
    store.sweep(t);
    for (const [ip, entry] of joinAttempts) if (entry.resetAt <= t) joinAttempts.delete(ip);
  }

  async function close(): Promise<void> {
    clearInterval(heartbeat);
    for (const set of sockets.values()) for (const c of set) c.ws.terminate();
    wss.close();
    await new Promise<void>((resolve) => server.close(() => resolve()));
  }

  return { server, store, tick, close };
}

async function readJson(req: IncomingMessage): Promise<unknown> {
  const chunks: Buffer[] = [];
  let size = 0;
  for await (const chunk of req) {
    size += (chunk as Buffer).length;
    if (size > MAX_BODY_BYTES) throw new SessionError('body_too_large', 'Request body is too large.', 413);
    chunks.push(chunk as Buffer);
  }
  if (size === 0) return {};
  try {
    return JSON.parse(Buffer.concat(chunks).toString('utf8'));
  } catch {
    throw new SessionError('bad_json', 'Request body must be JSON.', 400);
  }
}

function send(res: ServerResponse, status: number, body: unknown): void {
  if (res.headersSent) return;
  const json = JSON.stringify(body);
  res.writeHead(status, {
    'content-type': 'application/json; charset=utf-8',
    'content-length': Buffer.byteLength(json),
    'cache-control': 'no-store',
  });
  res.end(json);
}
