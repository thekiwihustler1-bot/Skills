// Sessions, join codes, member tokens and push tokens, held in memory.
//
// This is enough for one server process. To run several, or to survive a
// restart, put the same methods in front of a database such as Postgres or
// Redis.

import { createHash, randomBytes, randomInt } from 'node:crypto';
import type { PushTarget } from './push.js';
import type { Session } from './session.js';

const ENDED_SESSION_TTL_MS = 24 * 60 * 60 * 1000;

function hash(token: string): string {
  return createHash('sha256').update(token).digest('hex');
}

export class SessionStore {
  private sessions = new Map<string, Session>();
  /** Join code → session id, for sessions still in the lobby. */
  private codes = new Map<string, string>();
  /** sha256(token) → who it belongs to. Raw tokens are never stored. */
  private tokens = new Map<string, { sessionId: string; memberId: string }>();
  private push = new Map<string, PushTarget>();

  newCode(): string {
    for (;;) {
      const code = String(randomInt(0, 1_000_000)).padStart(6, '0');
      if (!this.codes.has(code)) return code;
    }
  }

  add(session: Session): void {
    this.sessions.set(session.id, session);
    if (session.status === 'lobby') this.codes.set(session.code, session.id);
  }

  get(id: string): Session | undefined {
    return this.sessions.get(id);
  }

  byCode(code: string): Session | undefined {
    const id = this.codes.get(code);
    return id ? this.sessions.get(id) : undefined;
  }

  /** Call after every change: frees the join code once a session leaves the lobby. */
  updated(session: Session): void {
    if (session.status !== 'lobby') this.codes.delete(session.code);
  }

  issueToken(sessionId: string, memberId: string): string {
    const token = randomBytes(32).toString('base64url');
    this.tokens.set(hash(token), { sessionId, memberId });
    return token;
  }

  authenticate(token: string): { session: Session; memberId: string } | undefined {
    const entry = this.tokens.get(hash(token));
    if (!entry) return undefined;
    const session = this.sessions.get(entry.sessionId);
    return session ? { session, memberId: entry.memberId } : undefined;
  }

  setPushTarget(memberId: string, target: PushTarget): void {
    this.push.set(memberId, target);
  }

  pushTarget(memberId: string): PushTarget | undefined {
    return this.push.get(memberId);
  }

  locked(): Session[] {
    return [...this.sessions.values()].filter((s) => s.status === 'locked');
  }

  /** Forgets sessions that ended more than a day ago. */
  sweep(now: number): void {
    for (const s of this.sessions.values()) {
      if (s.status === 'ended' && s.endedAt !== null && now - s.endedAt > ENDED_SESSION_TTL_MS) {
        this.sessions.delete(s.id);
        this.codes.delete(s.code);
        for (const m of s.members) this.push.delete(m.id);
        for (const [key, entry] of this.tokens) if (entry.sessionId === s.id) this.tokens.delete(key);
      }
    }
  }
}
