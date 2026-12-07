import assert from 'node:assert/strict';
import type { AddressInfo } from 'node:net';
import { after, before, describe, test } from 'node:test';
import { WebSocket } from 'ws';
import { createServer, type LockstepServer } from '../src/http.js';
import type { PushMessage, PushSender, PushTarget } from '../src/push.js';

class RecordingPush implements PushSender {
  sent: { target: PushTarget; message: PushMessage }[] = [];
  async send(target: PushTarget, message: PushMessage) {
    this.sent.push({ target, message });
  }
}

let app: LockstepServer;
let base: string;
let clock = Date.UTC(2026, 11, 5, 19, 0);
const push = new RecordingPush();

before(async () => {
  app = createServer({ push, now: () => clock });
  await new Promise<void>((resolve) => app.server.listen(0, '127.0.0.1', resolve));
  base = `http://127.0.0.1:${(app.server.address() as AddressInfo).port}`;
});

after(() => app.close());

async function call(method: string, path: string, body?: unknown, token?: string) {
  const res = await fetch(base + path, {
    method,
    headers: { 'content-type': 'application/json', ...(token ? { authorization: `Bearer ${token}` } : {}) },
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  return { status: res.status, body: (await res.json()) as any };
}

function live(sessionId: string, token: string) {
  const ws = new WebSocket(`${base.replace('http', 'ws')}/sessions/${sessionId}/live`, {
    headers: { authorization: `Bearer ${token}` },
  });
  const messages: any[] = [];
  const waiters: (() => void)[] = [];
  ws.on('message', (data) => {
    messages.push(JSON.parse(String(data)));
    waiters.splice(0).forEach((w) => w());
  });
  return {
    ws,
    messages,
    async next(predicate: (m: any) => boolean) {
      for (;;) {
        const found = messages.find(predicate);
        if (found) return found;
        await new Promise<void>((resolve) => waiters.push(resolve));
      }
    },
  };
}

describe('a date night over the API', () => {
  let sessionId: string;
  let alexToken: string;
  let jordanToken: string;

  test('Alex creates a session on an iPhone and Jordan joins from Android', async () => {
    const created = await call('POST', '/sessions', {
      name: 'Date night',
      you: { name: 'Alex', platform: 'ios', pushToken: 'apns-alex' },
    });
    assert.equal(created.status, 201);
    assert.match(created.body.session.code, /^\d{6}$/);
    assert.equal(created.body.session.autoReleaseMinutes, 360);
    sessionId = created.body.session.id;
    alexToken = created.body.token;

    const wrong = await call('POST', '/sessions/join', {
      code: created.body.session.code === '000000' ? '000001' : '000000',
      you: { name: 'Jordan', platform: 'android' },
    });
    assert.equal(wrong.status, 404);

    const joined = await call('POST', '/sessions/join', {
      code: created.body.session.code,
      you: { name: 'Jordan', platform: 'android', pushToken: 'fcm-jordan' },
    });
    assert.equal(joined.status, 201);
    assert.equal(joined.body.session.members.length, 2);
    jordanToken = joined.body.token;
  });

  test('requests need the right token', async () => {
    assert.equal((await call('GET', `/sessions/${sessionId}`)).status, 401);
    assert.equal((await call('GET', `/sessions/${sessionId}`, undefined, 'not-a-token')).status, 401);
    const other = await call('POST', '/sessions', { name: 'Other', you: { name: 'Sam', platform: 'ios' } });
    assert.equal((await call('GET', `/sessions/${other.body.session.id}`, undefined, alexToken)).status, 401);
  });

  test('bad input is rejected with a reason', async () => {
    const res = await call('POST', `/sessions/${sessionId}/apps`, { appCount: 0 }, alexToken);
    assert.equal(res.status, 400);
    assert.equal(res.body.error.code, 'invalid_request');
  });

  test('both phones lock once both have chosen apps', async () => {
    await call('POST', `/sessions/${sessionId}/apps`, { appCount: 4 }, alexToken);
    await call('POST', `/sessions/${sessionId}/apps`, { appCount: 5 }, jordanToken);
    const notHost = await call('POST', `/sessions/${sessionId}/lock`, {}, jordanToken);
    assert.equal(notHost.status, 403);

    const locked = await call('POST', `/sessions/${sessionId}/lock`, {}, alexToken);
    assert.equal(locked.status, 200);
    assert.equal(locked.body.session.status, 'locked');
    assert.equal(locked.body.session.autoReleaseAt, clock + 360 * 60_000);

    const jordanPush = push.sent.find((p) => p.target.token === 'fcm-jordan');
    assert.equal(jordanPush?.message.title, 'Date night has started');
  });

  test('phones hear about releases live, and the session ends when both release', async () => {
    const alexLive = live(sessionId, alexToken);
    await alexLive.next((m) => m.type === 'snapshot');

    clock += 118 * 60_000;
    await call('POST', `/sessions/${sessionId}/release`, {}, alexToken);
    const res = await call('POST', `/sessions/${sessionId}/release`, {}, jordanToken);
    assert.equal(res.body.session.status, 'ended');

    const ended = await alexLive.next((m) => m.events.some((e: any) => e.type === 'ended'));
    assert.equal(ended.session.endReason, 'everyone_released');
    alexLive.ws.close();

    const alexPush = push.sent.filter((p) => p.target.token === 'apns-alex').at(-1);
    assert.equal(alexPush?.message.body, 'Tap to unlock your apps.');

    const recap = await call('GET', `/sessions/${sessionId}/recap`, undefined, jordanToken);
    assert.equal(recap.body.recap.durationMs, 118 * 60_000);
  });

  test('live updates refuse a missing token', async () => {
    const ws = new WebSocket(`${base.replace('http', 'ws')}/sessions/${sessionId}/live`);
    const status = await new Promise<number>((resolve) => ws.on('unexpected-response', (_req, res) => resolve(res.statusCode ?? 0)));
    assert.equal(status, 401);
  });
});

test('join codes cannot be guessed quickly', async () => {
  let last = 0;
  for (let i = 0; i < 21; i++) {
    last = (await call('POST', '/sessions/join', { code: '999999', you: { name: 'Guess', platform: 'ios' } })).status;
  }
  assert.equal(last, 429);
});

test('safety auto-release runs on the server tick', async () => {
  const a = await call('POST', '/sessions', { name: 'Study hall', autoReleaseMinutes: 60, you: { name: 'Alex', platform: 'ios' } });
  // The join limit above was hit from this address, so move the clock past its window.
  clock += 2 * 60_000;
  app.tick();
  const b = await call('POST', '/sessions/join', { code: a.body.session.code, you: { name: 'Dev', platform: 'android' } });
  assert.equal(b.status, 201);
  const id = a.body.session.id;
  await call('POST', `/sessions/${id}/apps`, { appCount: 2 }, a.body.token);
  await call('POST', `/sessions/${id}/apps`, { appCount: 2 }, b.body.token);
  await call('POST', `/sessions/${id}/lock`, {}, a.body.token);

  clock += 61 * 60_000;
  app.tick();
  const after = await call('GET', `/sessions/${id}`, undefined, b.body.token);
  assert.equal(after.body.session.endReason, 'auto_release');
});
