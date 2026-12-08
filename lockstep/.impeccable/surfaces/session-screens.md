---
version: 1
slug: "session-screens"
primary_target: "session-screens"
related_targets: ["android/app/src/main/java/com/example/lockstep/ui","ios/Lockstep/Views"]
---

# Surface brief: session screens (iPhone + Android + design canvas)

Scope: every screen of a shared lock session, Home through Recap, on iOS (SwiftUI), Android (Compose) and the 16-board design canvas. Mode: Operate. Platform: adaptive.

Audience and job: two to twelve people at one table (couples, friends, families, study groups) who agree to put their phones away together. Each one glances at the screen for seconds, in dim evening light, to see who has locked, who has released, and what to tap.

Constraints: native controls and navigation on each OS; system UI text; the iOS shield is a system template; "Lockstep" is a working name, so there is no wordmark; the phone stack game is optional and stays off the headline path.

## Direction contract

THESIS: Your phone is checked in like a coat. Every member is a numbered ticket, and the lock is the moment every ticket tears at its perforation at once. We refuse the category default of a padlock hero, a countdown ring, and a grey list of avatars.

OWN-WORLD: The ground is warm charcoal (#1B1715) with a raised surface of #26201D. Ticket stock is coral-red (#EE5A43) with ink-black numerals (#1A110E) set in Sofia Sans Extra Condensed 800. UI text is cream (#F4EADB), and secondary text is a cream-tinted #BBAA95. Brass (#D6A548) is reserved for stamps that mark something needing attention ("Lock off", "Void"). Each ticket has a 4px radius, half-circle notches at the perforation, and one dashed perforation line. The primary button is filled cream with ink text. There are no icon circles and no stat-tile grids.

STORY: People see who is in, and that nobody gets their apps back until everyone hands their ticket back. They trust that it is fair because every stub is visible. They check in, lock together, and later hand back their own ticket.

FIRST VIEWPORT: This is the lobby. At the top sit a large title (the session name) and the six-digit code, spaced for reading aloud. A stack of full-width tickets follows, 88pt each. Each ticket shows "No. 041" at 40pt on the left, then the name and the phone type, a perforation at 74% of the width, and a stub that holds the person's state. The primary button, "Lock everyone's apps", is pinned at the bottom. On lock, every stub tears 12pt right and tilts 3°, all at the same time.

FORM: Coat-check ticket. It was position 1 on my ordered list of seven. The user picked this card over the assigned card (position 5, photo booth strip). The roll was degraded (no challengers, no quality-bar boards). seed:17bf71ea82ed935c

FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance

## Memorable moment

The simultaneous tear in the lobby. Releasing is the reverse gesture: your stub leaves the stack and an empty slot reads "Handed back".

## Unresolved

- Ticket numbers are derived client-side from the session code and join order. Server support is not needed yet.
