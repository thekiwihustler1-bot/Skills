import assert from 'node:assert/strict';
import { describe, test } from 'node:test';
import { pushMessagesFor } from '../src/push.js';
import * as r from '../src/session.js';

const T0 = Date.UTC(2026, 11, 5, 19, 0);
const MIN = 60_000;

function lobby(options: Partial<r.SessionInput> = {}) {
  const { session, host } = r.createSession(
    { name: 'Date night', host: { name: 'Alex', platform: 'ios' }, ...options },
    '482917',
    T0,
  );
  return { s: session, alex: host };
}

function lockedPair(options: Partial<r.SessionInput> = {}) {
  const { s, alex } = lobby(options);
  const { member: jordan } = r.joinSession(s, { name: 'Jordan', platform: 'android' }, T0);
  r.confirmApps(s, alex.id, 4);
  r.confirmApps(s, jordan.id, 5);
  r.lockSession(s, alex.id, T0 + MIN);
  return { s, alex, jordan };
}

function lockedTable(names: string[], options: Partial<r.SessionInput> = {}) {
  const { s, alex } = lobby({ name: "Dinner at Maya's", game: { stake: 'pays the bill' }, ...options });
  const people = names.map((name, i) => r.joinSession(s, { name, platform: i % 2 ? 'ios' : 'android' }, T0).member);
  for (const m of s.members) r.confirmApps(s, m.id, 3);
  r.lockSession(s, alex.id, T0 + MIN);
  return { s, alex, people };
}

describe('starting a session', () => {
  test('only the host can lock, and only once everyone has chosen apps', () => {
    const { s, alex } = lobby();
    assert.throws(() => r.lockSession(s, alex.id, T0), { code: 'need_more_people' });

    const { member: jordan } = r.joinSession(s, { name: 'Jordan', platform: 'android' }, T0);
    r.confirmApps(s, alex.id, 4);
    assert.throws(() => r.lockSession(s, alex.id, T0), { code: 'not_ready', message: 'Still choosing apps: Jordan.' });

    r.confirmApps(s, jordan.id, 5);
    assert.throws(() => r.lockSession(s, jordan.id, T0), { code: 'only_host' });

    const events = r.lockSession(s, alex.id, T0);
    assert.deepEqual(events, [{ type: 'locked', memberId: alex.id }]);
    assert.equal(s.status, 'locked');
    assert.ok(s.members.every((m) => m.status === 'locked' && m.lock === 'pending'));
    assert.ok(r.shouldBeLocked(s, jordan.id));
  });

  test('a session holds up to 12 people', () => {
    const { s } = lobby();
    for (let i = 1; i < r.MAX_MEMBERS; i++) r.joinSession(s, { name: `Guest ${i}`, platform: 'ios' }, T0);
    assert.equal(s.members.length, 12);
    assert.throws(() => r.joinSession(s, { name: 'One too many', platform: 'ios' }, T0), { code: 'session_full' });
  });

  test('nobody can join once phones are locked', () => {
    const { s } = lockedPair();
    assert.throws(() => r.joinSession(s, { name: 'Late', platform: 'ios' }, T0), { code: 'session_not_lobby' });
  });

  test('the host leaving the lobby cancels the session; a guest leaving does not', () => {
    const { s, alex } = lobby();
    const { member: jordan } = r.joinSession(s, { name: 'Jordan', platform: 'android' }, T0);
    r.leaveSession(s, jordan.id, T0);
    assert.equal(s.members.length, 1);
    assert.deepEqual(r.leaveSession(s, alex.id, T0), [{ type: 'ended', reason: 'cancelled' }]);
  });
});

describe('ending a session', () => {
  test('no phone unlocks until everyone has released', () => {
    const { s, alex, jordan } = lockedPair();
    r.releaseMember(s, alex.id, T0 + 60 * MIN);
    assert.equal(s.status, 'locked');
    assert.ok(r.shouldBeLocked(s, alex.id), 'releasing alone does not unlock your own phone');

    const events = r.releaseMember(s, jordan.id, T0 + 62 * MIN);
    assert.deepEqual(events.at(-1), { type: 'ended', reason: 'everyone_released' });
    assert.equal(s.status, 'ended');
    assert.ok(!r.shouldBeLocked(s, alex.id) && !r.shouldBeLocked(s, jordan.id));
  });

  test('a release can be taken back', () => {
    const { s, alex, jordan } = lockedPair();
    r.releaseMember(s, alex.id, T0);
    r.takeBackRelease(s, alex.id);
    r.releaseMember(s, jordan.id, T0);
    assert.equal(s.status, 'locked', 'Alex took it back, so the session keeps going');
  });

  test('safety auto-release ends the session after the set time', () => {
    const { s } = lockedPair({ autoReleaseMinutes: 120 });
    assert.deepEqual(r.tick(s, T0 + 120 * MIN), []);
    assert.deepEqual(r.tick(s, T0 + 121 * MIN), [{ type: 'ended', reason: 'auto_release' }]);
    assert.equal(s.endReason, 'auto_release');
  });

  test('auto-release can be turned off', () => {
    const { s } = lockedPair({ autoReleaseMinutes: null });
    assert.deepEqual(r.tick(s, T0 + 48 * 60 * MIN), []);
  });

  test('an emergency unlock takes that person out; the rest stay locked', () => {
    const { s, alex, jordan } = lockedPair();
    r.emergencyUnlock(s, jordan.id, T0 + 30 * MIN);
    assert.equal(s.status, 'locked');
    assert.ok(!r.shouldBeLocked(s, jordan.id));
    assert.ok(r.shouldBeLocked(s, alex.id));
    assert.throws(() => r.releaseMember(s, jordan.id, T0), { code: 'member_out' });

    r.releaseMember(s, alex.id, T0 + 40 * MIN);
    assert.equal(s.endReason, 'everyone_released');
  });

  test('emergency unlock can be turned off', () => {
    const { s, jordan } = lockedPair({ emergencyUnlock: false });
    assert.throws(() => r.emergencyUnlock(s, jordan.id, T0), { code: 'emergency_unlock_off' });
  });
});

describe('a lock that gets switched off', () => {
  test('is reported to everyone', () => {
    const { s, jordan } = lockedPair();
    r.reportLock(s, jordan.id, 'on', T0);
    assert.deepEqual(r.reportLock(s, jordan.id, 'off', T0), [{ type: 'lock_off', memberId: jordan.id }]);
    assert.deepEqual(r.reportLock(s, jordan.id, 'off', T0), [], 'repeat reports change nothing');
    assert.deepEqual(r.reportLock(s, jordan.id, 'on', T0), [{ type: 'lock_on', memberId: jordan.id }]);
  });
});

describe('phone stack game', () => {
  test('the first person to unlock loses; later ones do not change it', () => {
    const { s, people } = lockedTable(['Maya', 'Dev', 'Priya', 'Sam', 'Chris']);
    const chris = people[4]!;
    const sam = people[3]!;

    const events = r.emergencyUnlock(s, chris.id, T0 + 34 * MIN);
    assert.deepEqual(events, [
      { type: 'emergency_unlock', memberId: chris.id },
      { type: 'stack_broken', memberId: chris.id },
    ]);
    r.emergencyUnlock(s, sam.id, T0 + 50 * MIN);
    assert.equal(s.game?.brokenBy, chris.id);
    assert.equal(s.status, 'locked', 'the other four are still locked');
  });

  test('switching the lock off counts as unlocking', () => {
    const { s, people } = lockedTable(['Maya']);
    const maya = people[0]!;
    r.reportLock(s, maya.id, 'on', T0);
    const events = r.reportLock(s, maya.id, 'off', T0 + 5 * MIN);
    assert.deepEqual(events.at(-1), { type: 'stack_broken', memberId: maya.id });
    assert.equal(s.game?.brokenHow, 'lock_off');
  });

  test('a phone that never managed to lock does not lose the game', () => {
    const { s, people } = lockedTable(['Maya']);
    r.reportLock(s, people[0]!.id, 'off', T0);
    assert.equal(s.game?.brokenBy, null);
  });

  test('the recap names who pays and who tried hardest', () => {
    const { s, alex, people } = lockedTable(['Maya', 'Dev', 'Priya', 'Sam', 'Chris']);
    const [maya, dev, , , chris] = people;
    for (let i = 0; i < 9; i++) r.recordBlockedOpen(s, dev!.id);
    r.recordBlockedOpen(s, alex.id);
    r.emergencyUnlock(s, chris!.id, T0 + 34 * MIN);
    for (const m of s.members) if (m.status === 'locked') r.releaseMember(s, m.id, T0 + 161 * MIN);

    const recap = r.recap(s);
    assert.equal(recap.durationMs, 160 * MIN);
    assert.equal(recap.people, 6);
    assert.equal(recap.lastedToEnd, 5);
    assert.equal(recap.blockedOpens, 10);
    assert.deepEqual(recap.mostTries, { id: dev!.id, name: 'Dev', count: 9 });
    assert.ok(recap.zeroTries.includes(maya!.name));
    assert.ok(!recap.zeroTries.includes('Chris'), 'people who unlocked are not praised for zero tries');
    assert.equal(recap.stack?.loserName, 'Chris');
    assert.equal(recap.stack?.stake, 'pays the bill');
  });
});

describe('push notifications', () => {
  test('iPhones are asked to tap to unlock; Android phones are told they are unlocked', () => {
    const { s, alex, jordan } = lockedPair();
    r.releaseMember(s, alex.id, T0);
    const [, ended] = r.releaseMember(s, jordan.id, T0);
    const messages = pushMessagesFor(s, ended!);
    const forAlex = messages.find((m) => m.memberId === alex.id)!.message;
    const forJordan = messages.find((m) => m.memberId === jordan.id)!.message;
    assert.equal(forAlex.body, 'Tap to unlock your apps.');
    assert.equal(forJordan.body, 'Your apps are unlocked.');
  });

  test('a broken stack tells everyone else who pays', () => {
    const { s, people } = lockedTable(['Chris']);
    const chris = people[0]!;
    const events = r.emergencyUnlock(s, chris.id, T0);
    const messages = events.flatMap((e) => pushMessagesFor(s, e));
    assert.equal(messages.length, 1, 'only the stack message, not a second emergency-unlock message');
    assert.equal(messages[0]!.message.title, 'Chris broke the stack');
    assert.equal(messages[0]!.message.body, 'Chris pays the bill.');
    assert.ok(messages.every((m) => m.memberId !== chris.id));
  });

  test('a nudge goes only to people who have not released', () => {
    const { s, alex, people } = lockedTable(['Maya', 'Sam']);
    const [maya, sam] = people;
    r.releaseMember(s, maya!.id, T0);
    const [event] = r.nudge(s, alex.id);
    assert.deepEqual(pushMessagesFor(s, event!).map((m) => m.memberId), [sam!.id]);
  });
});
