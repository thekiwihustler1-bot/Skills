// Push notifications: which member hears about which event, and what it says.
//
// Sending is behind the PushSender interface. The real senders (Apple's push
// service for iPhones, Firebase Cloud Messaging for Android) need keys from
// your developer accounts, so they are not wired up yet: LogPushSender
// prints what would be sent.

import type { Member, Platform, Session, SessionEvent } from './session.js';

export interface PushTarget {
  platform: Platform;
  token: string;
}

export interface PushMessage {
  title: string;
  body: string;
  /** Shown even in Focus modes where the platform allows it. */
  timeSensitive: boolean;
  data: Record<string, string>;
}

export interface PushSender {
  send(target: PushTarget, message: PushMessage): Promise<void>;
}

export class LogPushSender implements PushSender {
  async send(target: PushTarget, message: PushMessage): Promise<void> {
    console.log(`[push → ${target.platform}] ${message.title}: ${message.body}`);
  }
}

function msg(s: Session, event: SessionEvent, title: string, body: string, timeSensitive = false): PushMessage {
  return { title, body, timeSensitive, data: { sessionId: s.id, event: event.type } };
}

function name(s: Session, memberId: string): string {
  return s.members.find((m) => m.id === memberId)?.name ?? 'Someone';
}

/** Members who are still in a running session, apart from `exceptId`. */
function others(s: Session, exceptId: string, filter: (m: Member) => boolean = () => true): Member[] {
  return s.members.filter((m) => m.id !== exceptId && m.status !== 'out' && filter(m));
}

export function pushMessagesFor(s: Session, event: SessionEvent): { memberId: string; message: PushMessage }[] {
  const to = (members: Member[], build: (m: Member) => PushMessage) =>
    members.map((m) => ({ memberId: m.id, message: build(m) }));

  switch (event.type) {
    case 'member_joined': {
      const host = s.members.filter((m) => m.isHost && m.id !== event.memberId);
      return to(host, () => msg(s, event, s.name, `${name(s, event.memberId)} joined.`));
    }
    case 'locked':
      // iPhones can only apply the lock while Lockstep is open, so ask them to open it.
      return to(others(s, event.memberId), (m) =>
        m.platform === 'ios'
          ? msg(s, event, `${s.name} has started`, 'Open Lockstep to lock your apps.', true)
          : msg(s, event, `${s.name} has started`, 'Your apps are locked until everyone releases.'),
      );
    case 'released':
      return to(others(s, event.memberId, (m) => m.status === 'locked'), () =>
        msg(s, event, `${name(s, event.memberId)} is ready to wrap up`, 'Release your phone when you are ready too.'),
      );
    case 'nudge':
      return to(
        s.members.filter((m) => event.targetIds.includes(m.id)),
        () => msg(s, event, `${name(s, event.memberId)} is waiting on you`, `Tap to release your phone and end ${s.name}.`, true),
      );
    case 'not_yet': {
      const later = event.minutes ? `Give it ${event.minutes} more minutes.` : 'Not yet.';
      return to(others(s, event.memberId, (m) => m.status === 'released'), () =>
        msg(s, event, `${name(s, event.memberId)} isn't ready yet`, later),
      );
    }
    case 'lock_off':
      return to(others(s, event.memberId), () =>
        msg(s, event, `${name(s, event.memberId)}'s lock was turned off`, 'Their apps are not locked anymore. Yours still are.', true),
      );
    case 'stack_broken': {
      const who = name(s, event.memberId);
      return to(others(s, event.memberId), () => msg(s, event, `${who} broke the stack`, `${who} ${s.game?.stake ?? 'loses'}.`));
    }
    case 'emergency_unlock':
      if (s.game) return []; // the stack_broken message covers it
      return to(others(s, event.memberId), () =>
        msg(s, event, `${name(s, event.memberId)} used an emergency unlock`, 'Everyone else is still locked.'),
      );
    case 'ended':
      if (event.reason === 'cancelled') {
        return to(s.members.filter((m) => !m.isHost), () => msg(s, event, s.name, 'The session was cancelled.'));
      }
      if (event.reason === 'everyone_out') return [];
      return to(
        s.members.filter((m) => m.status !== 'out'),
        (m) => {
          if (event.reason === 'auto_release') {
            // Both platforms schedule this on the phone itself, so it has already happened.
            return msg(s, event, `${s.name}: safety auto-release`, 'Your apps are unlocked.', true);
          }
          // iPhones finish unlocking inside Lockstep; Android unlocks straight away.
          const body = m.platform === 'ios' ? 'Tap to unlock your apps.' : 'Your apps are unlocked.';
          return msg(s, event, 'Everyone released', body, true);
        },
      );
    default:
      return [];
  }
}
