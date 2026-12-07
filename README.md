# Skills

Skills for Claude Code. Each skill lives in `.claude/skills/<name>/`, so any Claude Code session that has this repository loads them automatically.

## Included

| Skill | What it does | Source | Version | Licence |
| --- | --- | --- | --- | --- |
| `impeccable` | Design, redesign, critique and polish websites and app interfaces. | [pbakaus/impeccable](https://github.com/pbakaus/impeccable) | 4.13.1 | Apache 2.0 (see `.claude/skills/impeccable/LICENSE` and `NOTICE.md`) |

The `impeccable` folder is the unmodified skill as installed by `npx skills add pbakaus/impeccable -a claude-code`, with the project's `LICENSE` and `NOTICE.md` added alongside it.

## Projects

| Folder | What it is |
| --- | --- |
| [`lockstep/`](lockstep/README.md) | Lockstep: a phone app that locks social apps for everyone in a session until all of them release. Session server, Android app and iPhone app. |

## Updating a skill

Reinstall it with the same command, then copy the new folder over the one in `.claude/skills/`.
