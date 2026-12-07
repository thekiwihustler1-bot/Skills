// The rules of a Lockstep session, as pure functions over plain data.
//
// Nothing here talks to the network or the clock: callers pass `now` in,
// which keeps every rule easy to test. Each operation changes the session
// in place and returns the events it caused, so the server can broadcast
// them and send push notifications.

import { randomUUID } from 'node:crypto';

export const MAX_MEMBERS = 12;
export const MIN_MEMBERS_TO_LOCK = 2;
export const DEFAULT_AUTO_RELEASE_MINUTES = 6 * 60;
export const DEFAULT_STAKE = 'pays the bill';

export type Platform = 'ios' | 'android';
export type LockMode = 'social' | 'custom';
export type SessionStatus = 'lobby' | 'locked' | 'ended';
/** joined → ready (apps confirmed) → locked → released; `out` = used an emergency unlock. */
export type MemberStatus = 'joined' | 'ready' | 'locked' | 'released' | 'out';
/** What the phone itself reports: `pending` until it confirms the lock is on. */
export type LockState = 'pending' | 'on' | 'off';
export type EndReason = 'everyone_released' | 'auto_release' | 'everyone_out' | 'cancelled';

export interface Member {
  id: string;
  name: string;
  platform: Platform;
  isHost: boolean;
  status: MemberStatus;
  /** How many apps this phone locks. Phones choose their own apps; iPhones can't share names. */
  appCount: number | null;
  lock: LockState | null;
  releasedAt: number | null;
  outAt: number | null;
  blockedOpens: number;
  joinedAt: number;
}

export interface StackGame {
  /** What the loser does, written to follow a name: "pays the bill". */
  stake: string;
  brokenBy: string | null;
  brokenAt: number | null;
  brokenHow: 'emergency_unlock' | 'lock_off' | null;
}

export interface Session {
  id: string;
  code: string;
  name: string;
  mode: LockMode;
  autoReleaseMinutes: number | null;
  emergencyUnlock: boolean;
  game: StackGame | null;
  status: SessionStatus;
  members: Member[];
  createdAt: number;
  lockedAt: number | null;
  endedAt: number | null;
  endReason: EndReason | null;
  version: number;
}

export type SessionEvent =
  | { type: 'member_joined'; memberId: string }
  | { type: 'member_left'; memberId: string }
  | { type: 'member_ready'; memberId: string }
  | { type: 'locked'; memberId: string }
  | { type: 'released'; memberId: string }
  | { type: 'release_taken_back'; memberId: string }
  | { type: 'emergency_unlock'; memberId: string }
  | { type: 'lock_on'; memberId: string }
  | { type: 'lock_off'; memberId: string }
  | { type: 'stack_broken'; memberId: string }
  | { type: 'nudge'; memberId: string; targetIds: string[] }
  | { type: 'not_yet'; memberId: string; minutes: number | null }
  | { type: 'ended'; reason: EndReason };

export class SessionError extends Error {
  constructor(
    public readonly code: string,
    message: string,
    public readonly status = 409,
  ) {
    super(message);
  }
}

export interface MemberInput {
  name: string;
  platform: Platform;
}

export interface SessionInput {
  name: string;
  mode?: LockMode;
  autoReleaseMinutes?: number | null;
  emergencyUnlock?: boolean;
  game?: { stake?: string } | null;
  host: MemberInput;
}

function newMember(input: MemberInput, isHost: boolean, now: number): Member {
  return {
    id: randomUUID(),
    name: input.name.trim(),
    platform: input.platform,
    isHost,
    status: 'joined',
    appCount: null,
    lock: null,
    releasedAt: null,
    outAt: null,
    blockedOpens: 0,
    joinedAt: now,
  };
}

export function createSession(input: SessionInput, code: string, now: number): { session: Session; host: Member } {
  const host = newMember(input.host, true, now);
  const session: Session = {
    id: randomUUID(),
    code,
    name: input.name.trim(),
    mode: input.mode ?? 'social',
    autoReleaseMinutes: input.autoReleaseMinutes === undefined ? DEFAULT_AUTO_RELEASE_MINUTES : input.autoReleaseMinutes,
    emergencyUnlock: input.emergencyUnlock ?? true,
    game: input.game
      ? { stake: input.game.stake?.trim() || DEFAULT_STAKE, brokenBy: null, brokenAt: null, brokenHow: null }
      : null,
    status: 'lobby',
    members: [host],
    createdAt: now,
    lockedAt: null,
    endedAt: null,
    endReason: null,
    version: 1,
  };
  return { session, host };
}

export function getMember(s: Session, memberId: string): Member {
  const m = s.members.find((x) => x.id === memberId);
  if (!m) throw new SessionError('not_a_member', 'You are not in this session.', 403);
  return m;
}

function requireStatus(s: Session, status: SessionStatus): void {
  if (s.status === status) return;
  const messages: Record<SessionStatus, string> = {
    lobby: 'This session has already started.',
    locked: s.status === 'lobby' ? 'This session has not started yet.' : 'This session has ended.',
    ended: 'This session has not ended yet.',
  };
  throw new SessionError(`session_not_${status}`, messages[status]);
}

function changed(s: Session, events: SessionEvent[]): SessionEvent[] {
  s.version += 1;
  return events;
}

export function joinSession(s: Session, input: MemberInput, now: number): { member: Member; events: SessionEvent[] } {
  requireStatus(s, 'lobby');
  if (s.members.length >= MAX_MEMBERS) {
    throw new SessionError('session_full', `A session can have up to ${MAX_MEMBERS} people.`);
  }
  const member = newMember(input, false, now);
  s.members.push(member);
  return { member, events: changed(s, [{ type: 'member_joined', memberId: member.id }]) };
}

/** A phone has chosen which apps it will lock. Can be repeated to change them. */
export function confirmApps(s: Session, memberId: string, appCount: number): SessionEvent[] {
  requireStatus(s, 'lobby');
  const m = getMember(s, memberId);
  if (!Number.isInteger(appCount) || appCount < 1) {
    throw new SessionError('no_apps', 'Choose at least one app to lock.', 400);
  }
  m.appCount = appCount;
  m.status = 'ready';
  return changed(s, [{ type: 'member_ready', memberId }]);
}

export function leaveSession(s: Session, memberId: string, now: number): SessionEvent[] {
  requireStatus(s, 'lobby');
  const m = getMember(s, memberId);
  if (m.isHost) return changed(s, end(s, 'cancelled', now));
  s.members = s.members.filter((x) => x.id !== memberId);
  return changed(s, [{ type: 'member_left', memberId }]);
}

export function lockSession(s: Session, memberId: string, now: number): SessionEvent[] {
  requireStatus(s, 'lobby');
  const m = getMember(s, memberId);
  if (!m.isHost) throw new SessionError('only_host', 'Only the person who started the session can lock it.', 403);
  if (s.members.length < MIN_MEMBERS_TO_LOCK) {
    throw new SessionError('need_more_people', 'Invite at least one other person first.');
  }
  const notReady = s.members.filter((x) => x.status !== 'ready');
  if (notReady.length > 0) {
    const names = notReady.map((x) => x.name).join(', ');
    throw new SessionError('not_ready', `Still choosing apps: ${names}.`);
  }
  s.status = 'locked';
  s.lockedAt = now;
  for (const x of s.members) {
    x.status = 'locked';
    x.lock = 'pending';
  }
  return changed(s, [{ type: 'locked', memberId }]);
}

function requireInSession(s: Session, memberId: string): Member {
  requireStatus(s, 'locked');
  const m = getMember(s, memberId);
  if (m.status === 'out') throw new SessionError('member_out', 'You already left this session with an emergency unlock.');
  return m;
}

export function releaseMember(s: Session, memberId: string, now: number): SessionEvent[] {
  const m = requireInSession(s, memberId);
  if (m.status === 'released') return [];
  m.status = 'released';
  m.releasedAt = now;
  return changed(s, [{ type: 'released', memberId }, ...checkEnd(s, now)]);
}

export function takeBackRelease(s: Session, memberId: string): SessionEvent[] {
  const m = requireInSession(s, memberId);
  if (m.status !== 'released') return [];
  m.status = 'locked';
  m.releasedAt = null;
  return changed(s, [{ type: 'release_taken_back', memberId }]);
}

export function emergencyUnlock(s: Session, memberId: string, now: number): SessionEvent[] {
  const m = requireInSession(s, memberId);
  if (!s.emergencyUnlock) {
    throw new SessionError('emergency_unlock_off', 'Emergency unlock is turned off for this session.', 403);
  }
  m.status = 'out';
  m.outAt = now;
  m.lock = null;
  const events: SessionEvent[] = [{ type: 'emergency_unlock', memberId }];
  events.push(...breakStack(s, m, 'emergency_unlock', now));
  events.push(...checkEnd(s, now));
  return changed(s, events);
}

/** The phone reports whether its lock is actually in force. */
export function reportLock(s: Session, memberId: string, state: 'on' | 'off', now: number): SessionEvent[] {
  const m = requireInSession(s, memberId);
  const previous = m.lock;
  if (previous === state) return [];
  m.lock = state;
  if (state === 'on') return changed(s, [{ type: 'lock_on', memberId }]);
  const events: SessionEvent[] = [{ type: 'lock_off', memberId }];
  // Switching a lock off after it was on counts as unlocking first.
  if (previous === 'on') events.push(...breakStack(s, m, 'lock_off', now));
  return changed(s, events);
}

/** Someone tried to open a locked app. Counted for the recap; nobody is notified. */
export function recordBlockedOpen(s: Session, memberId: string): void {
  const m = requireInSession(s, memberId);
  m.blockedOpens += 1;
  s.version += 1;
}

export function nudge(s: Session, memberId: string, targetIds?: string[]): SessionEvent[] {
  requireInSession(s, memberId);
  const waiting = s.members.filter((x) => x.status === 'locked' && x.id !== memberId).map((x) => x.id);
  const targets = targetIds ? targetIds.filter((id) => waiting.includes(id)) : waiting;
  if (targets.length === 0) return [];
  return [{ type: 'nudge', memberId, targetIds: targets }];
}

/** "Not yet" / "15 more min" in answer to someone else's release. */
export function notYet(s: Session, memberId: string, minutes: number | null): SessionEvent[] {
  const m = requireInSession(s, memberId);
  if (m.status !== 'locked') return [];
  return [{ type: 'not_yet', memberId, minutes }];
}

/** Call regularly: ends sessions whose safety auto-release time has passed. */
export function tick(s: Session, now: number): SessionEvent[] {
  if (s.status !== 'locked' || s.lockedAt === null || s.autoReleaseMinutes === null) return [];
  if (now < autoReleaseAt(s)!) return [];
  return changed(s, end(s, 'auto_release', now));
}

export function autoReleaseAt(s: Session): number | null {
  if (s.lockedAt === null || s.autoReleaseMinutes === null) return null;
  return s.lockedAt + s.autoReleaseMinutes * 60_000;
}

function breakStack(s: Session, m: Member, how: 'emergency_unlock' | 'lock_off', now: number): SessionEvent[] {
  if (!s.game || s.game.brokenBy) return [];
  s.game.brokenBy = m.id;
  s.game.brokenAt = now;
  s.game.brokenHow = how;
  return [{ type: 'stack_broken', memberId: m.id }];
}

/** Ends the session once everyone still in it has released. */
function checkEnd(s: Session, now: number): SessionEvent[] {
  const stillIn = s.members.filter((x) => x.status === 'locked' || x.status === 'released');
  if (stillIn.length === 0) return end(s, 'everyone_out', now);
  if (stillIn.every((x) => x.status === 'released')) return end(s, 'everyone_released', now);
  return [];
}

function end(s: Session, reason: EndReason, now: number): SessionEvent[] {
  s.status = 'ended';
  s.endedAt = now;
  s.endReason = reason;
  for (const x of s.members) if (x.lock !== null) x.lock = 'off';
  return [{ type: 'ended', reason }];
}

/** Whether this member's phone should be locking apps right now. */
export function shouldBeLocked(s: Session, memberId: string): boolean {
  if (s.status !== 'locked') return false;
  const m = s.members.find((x) => x.id === memberId);
  return !!m && (m.status === 'locked' || m.status === 'released');
}

export interface Recap {
  name: string;
  durationMs: number;
  people: number;
  lastedToEnd: number;
  blockedOpens: number;
  endReason: EndReason | null;
  members: { id: string; name: string; blockedOpens: number; out: boolean }[];
  mostTries: { id: string; name: string; count: number } | null;
  zeroTries: string[];
  stack: { stake: string; loserId: string; loserName: string; at: number; how: 'emergency_unlock' | 'lock_off' } | null;
}

export function recap(s: Session): Recap {
  requireStatus(s, 'ended');
  const members = s.members.map((m) => ({ id: m.id, name: m.name, blockedOpens: m.blockedOpens, out: m.status === 'out' }));
  const top = [...members].sort((a, b) => b.blockedOpens - a.blockedOpens)[0];
  const loser = s.game?.brokenBy ? s.members.find((m) => m.id === s.game!.brokenBy) : undefined;
  return {
    name: s.name,
    durationMs: s.lockedAt !== null && s.endedAt !== null ? s.endedAt - s.lockedAt : 0,
    people: members.length,
    lastedToEnd: members.filter((m) => !m.out).length,
    blockedOpens: members.reduce((n, m) => n + m.blockedOpens, 0),
    endReason: s.endReason,
    members,
    mostTries: top && top.blockedOpens > 0 ? { id: top.id, name: top.name, count: top.blockedOpens } : null,
    zeroTries: members.filter((m) => m.blockedOpens === 0 && !m.out).map((m) => m.name),
    stack:
      s.game && loser && s.game.brokenAt !== null && s.game.brokenHow
        ? { stake: s.game.stake, loserId: loser.id, loserName: loser.name, at: s.game.brokenAt, how: s.game.brokenHow }
        : null,
  };
}
