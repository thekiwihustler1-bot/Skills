---
name: Lockstep
description: A shared social-media lock where everyone's phone is checked in like a coat.
colors:
  ground: "#1B1715"
  surface: "#26201D"
  surface-raised: "#312925"
  hairline: "#3A302B"
  outline: "#6B5B50"
  cream: "#F4EADB"
  muted-cream: "#BBAA95"
  ticket-coral: "#EE5A43"
  ink: "#1A110E"
  ink-soft: "#341A14"
  brass: "#D6A548"
  cream-tint: "rgba(244, 234, 219, 0.10)"
  ticket-tint: "rgba(238, 90, 67, 0.18)"
typography:
  display:
    fontFamily: "Sofia Sans Extra Condensed, sans-serif"
    fontSize: "40px"
    fontWeight: 800
    lineHeight: 1
  code:
    fontFamily: "Sofia Sans Extra Condensed, sans-serif"
    fontSize: "40px"
    fontWeight: 800
    lineHeight: 1
    letterSpacing: "0.05em"
    fontFeature: "tnum"
  ticket-number:
    fontFamily: "Sofia Sans Extra Condensed, sans-serif"
    fontSize: "44px"
    fontWeight: 800
    lineHeight: 0.86
    fontFeature: "tnum"
  stub-label:
    fontFamily: "Sofia Sans Extra Condensed, sans-serif"
    fontSize: "18px"
    fontWeight: 700
    lineHeight: 1
  headline:
    fontFamily: "system-ui, -apple-system, Roboto, sans-serif"
    fontSize: "22px"
    fontWeight: 500
    lineHeight: 1.27
  body:
    fontFamily: "system-ui, -apple-system, Roboto, sans-serif"
    fontSize: "16px"
    fontWeight: 400
    lineHeight: 1.5
  label:
    fontFamily: "system-ui, -apple-system, Roboto, sans-serif"
    fontSize: "13px"
    fontWeight: 400
    lineHeight: 1.38
rounded:
  stamp: "3px"
  ticket: "4px"
  group: "12px"
  button-ios: "14px"
  pill: "9999px"
spacing:
  hairline: "1px"
  xs: "4px"
  sm: "8px"
  md: "12px"
  lg: "16px"
  xl: "20px"
components:
  button-primary:
    backgroundColor: "{colors.cream}"
    textColor: "{colors.ink}"
    rounded: "{rounded.pill}"
    height: "56px"
    padding: "16px 24px"
  button-primary-disabled:
    backgroundColor: "rgba(244, 234, 219, 0.12)"
    textColor: "rgba(244, 234, 219, 0.45)"
  button-secondary:
    backgroundColor: "{colors.surface-raised}"
    textColor: "{colors.cream}"
    rounded: "{rounded.pill}"
    height: "56px"
  button-tonal:
    backgroundColor: "{colors.ticket-tint}"
    textColor: "{colors.ticket-coral}"
    rounded: "{rounded.pill}"
    padding: "8px 16px"
  button-quiet:
    textColor: "{colors.ticket-coral}"
    height: "48px"
  ticket:
    backgroundColor: "{colors.ticket-coral}"
    textColor: "{colors.ink}"
    rounded: "{rounded.ticket}"
    height: "88px"
  ticket-compact:
    backgroundColor: "{colors.ticket-coral}"
    textColor: "{colors.ink}"
    rounded: "{rounded.ticket}"
    height: "56px"
  ticket-dim:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.muted-cream}"
    rounded: "{rounded.ticket}"
  stamp:
    backgroundColor: "{colors.brass}"
    textColor: "{colors.ink}"
    typography: "{typography.stub-label}"
    rounded: "{rounded.stamp}"
    padding: "2px 8px"
  recap-ticket:
    backgroundColor: "{colors.cream}"
    textColor: "{colors.ink}"
    rounded: "{rounded.ticket}"
    padding: "20px"
  row-group:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.cream}"
    rounded: "{rounded.group}"
---

# Design System: Lockstep

## Overview

**Creative North Star: "The Coat Check"**

Your phone is checked in like a coat. Every person in a session holds a numbered coral ticket, and the lock is the moment every ticket tears at its perforation at once. Handing your phone's apps back is handing your ticket back: the stub leaves, and a dashed outline marks where it was. The whole system is built so a person glancing down at a dim table, for two seconds, can count stubs and know who is still holding.

The ground is warm charcoal, never blue-black. The tickets are the only saturated thing on most screens, so the eye goes to people first. Everything that is not a ticket stays quiet and native: system text, platform controls, a cream main button. One condensed typeface, used only for numbers and titles, carries the coat-check voice.

The world refuses the category defaults of a screen-time app: no padlock hero, no countdown ring, no grey avatar list, no stat-tile dashboard, nothing that feels like parental controls or a productivity tracker.

**Key Characteristics:**
- Numbered coral tickets with a perforation at 72% of the width and half-circle notches.
- A stub per person that tells their state: whole, torn, handed back, off, left.
- One authored motion: the simultaneous tear on lock.
- Warm charcoal ground; cream text and a cream main button; brass only for attention.
- Native navigation and controls on each OS; the condensed face only in display moments.

## Colors

A warm, low-light palette: charcoal ground, cream type, coral ticket stock, brass for warnings.

### Primary
- **Ticket Coral** (ticket-coral): the ticket stock itself, the tint for toggles, checkboxes and quiet actions, and the "Allowed" check. On the ground it reads at 5.2:1.

### Tertiary
- **Brass** (brass): attention only. Stamps that mark something wrong or final ("Lock off", "Left early", "Pays the bill") and the warning sign on notices.

### Neutral
- **Warm Charcoal** (ground): every screen's background.
- **Coat-Room Brown** (surface): grouped rows, dim tickets, dialogs.
- **Raised Brown** (surface-raised): secondary buttons on iPhone, pressed rows.
- **Seam** (hairline): dividers inside groups, the outline of a dim ticket.
- **Worn Edge** (outline): outlined buttons, segmented-button borders, chevrons.
- **Cream** (cream): primary text, the main button, the recap ticket. 14.9:1 on the ground.
- **Muted Cream** (muted-cream): secondary text, captions, notes. 7.9:1 on the ground.
- **Ink** (ink) and **Soft Ink** (ink-soft): text printed on coral or cream. Ink on coral reads at 5.5:1; soft ink is for the line under a name.
- **Cream Tint** and **Ticket Tint**: 10% cream and 18% coral washes for icon buttons and tonal buttons.

### Named Rules
**The Ticket Is The Colour Rule.** Coral is ticket stock. Outside tickets it appears only as the tint of a control, never as a card fill, banner or background.

**The Brass Means Trouble Rule.** Brass marks a stamp or warning, never decoration. If nothing needs attention, no brass is on screen.

## Typography

**Display Font:** Sofia Sans Extra Condensed (ExtraBold 800, Bold 700), bundled in both apps under the SIL Open Font License.
**Body Font:** the platform's own: SF Pro on iPhone (Dynamic Type text styles), Roboto on Android (sp units).

**Character:** a tall, tight ticket-printer numeral beside the plainest possible system text. The condensed face sets the mood; the system face does the work.

### Hierarchy
- **Display** (800, 40, line-height 1): screen titles such as the session name, "Phones down", "Your apps are back".
- **Code** (800, 40, 0.05em tracking, tabular numerals): the six-digit code, spaced 3 + 3 for reading aloud.
- **Ticket number** (800, 44 / 30 compact, tabular numerals): "041" on a ticket, under a small "No." at 13 / 11.
- **Stub label** (700, 18 / 16 compact): the state on a stub ("Locked", "Handed back", "Your call"), and stamps at 15 / 13.
- **Headline** (system, 22, line-height 28; medium on Android, semibold on iPhone): status lines ("Waiting on Jordan", "Chris broke the stack").
- **Body** (system, 16–17): explanations; muted cream for secondary lines at 15.
- **Label** (system, 13): captions under buttons and section headers in forms.

### Named Rules
**The Numbers Get The Ticket Face Rule.** The condensed face is only for ticket numbers, the code, stub labels, stamps, recap values and screen titles. Buttons, rows, fields and body text use the system font.

**The Tabular Numbers Rule.** Every number that can change or sits in a column uses tabular figures, so times and counts do not shift.

## Layout

One column, top to bottom: title, status, the ticket stack, notes, then the actions pinned to the bottom within thumb reach. Margins are 16dp on Android and 20pt on iPhone. Sections sit 18–20 apart; a ticket stack is 12–14 apart, and 8 apart when more than three people are in the session, which also switches tickets to the 56-tall compact size. While locked in a group, tickets sort by who is still holding first, then lock off, then handed back, then left. Footers hold at most one cream button, one secondary button, one caption and one quiet action.

## Elevation & Depth

Flat. Depth comes from tonal layering (ground, surface, raised surface) and from the ticket's own geometry: notches, perforation holes, and the torn stub tilted off its body. The apps add no shadows of their own; platform components keep their default elevation (Material dialogs, iOS alerts).

### Named Rules
**The Paper Not Plastic Rule.** A ticket is flat stock. No bevels, gloss, gradients, paper grain or drop shadows to fake physicality; the tear is the only thing that makes it feel physical.

## Shapes

Tickets have tight 4 corners, a half-circle notch (6, or 5 compact) top and bottom at the perforation, and a column of 2.5-radius holes on an 8 pitch down the perforation. The stub is the mirror of the body. A handed-back or left stub is drawn as a 1.25 dashed outline at 32% cream. An empty place for someone who has not joined is a dashed 4-corner slot. The recap ticket is a tall cream ticket with an 8 notch on each side at the perforation, 64 above the bottom. Groups of rows use 12 corners; main buttons are pills on Android and 14-corner continuous rectangles on iPhone; stamps use 3 corners and are tilted −5°.

## Components

### Buttons
- **Shape:** pill on Android (56dp tall); continuous 14 corners on iPhone (52pt tall).
- **Primary:** cream with ink label. One per screen at most: "Lock everyone's apps", "Hand back my ticket" when someone is waiting, "Nudge Jordan", "Done".
- **Secondary:** outlined in Worn Edge on Android, Raised Brown fill on iPhone, cream label.
- **Tonal:** Ticket Tint with a coral label, for small row actions like "Turn on" and "Open battery settings". Hit area stays 44pt / 48dp.
- **Quiet:** coral text only, for "Emergency unlock"; muted cream for "Leave session" and "Cancel session".
- **Disabled:** cream at 12% with the label at 45%.

### Ticket (signature component)
- **Body:** coral, number left ("No." over "041"), then name (semibold 17 / 16) and phone type (13 / 12, soft ink).
- **Stub:** 28% of the width, right of the perforation, holding the state label.
- **States:** Whole (attached: lobby, setup), Torn (locked: body shifts 4 left, stub shifts 6 right and 2 down and tilts 2° around its bottom-left corner), Handed back (dashed empty stub, cream label with a check, time below), Off (dim Coat-Room Brown ticket, brass "Lock off" stamp, brass "Off" stub), Left (dim ticket, stamp, dashed stub, time).
- **Motion:** on arriving at the session within 10 seconds of the lock, every torn stub starts attached and tears over 900ms on cubic-bezier(0.16, 1, 0.3, 1) after a 300ms pause, all at once, with a heavy haptic at about 450ms. With Reduce Motion (iPhone) or animations removed (Android) the stubs appear already torn.
- **Accessibility:** read as one element: "Ticket 041, Alex (you), iPhone, Locked".

### Recap ticket
Cream stock with ink text: a condensed headline (the session name, or who pays the stake), a soft-ink subline, then rows of label (15, soft ink) and value (condensed 24, tabular) divided by ink at 14%. Below the dashed perforation, the stub carries "No. 041 & 042" or "No. 107 to 112" and the code.

### Row groups and forms
Rows on Coat-Room Brown at 12 corners, separated by Seam hairlines inset 16. Title in cream, detail in muted cream, a trailing value or control. iPhone forms are native grouped Forms with sentence-case section headers; Android uses outlined text fields, Material switches tinted coral, and Material single-choice segmented buttons tinted with Ticket Tint.

### Notices
A brass warning sign, a cream headline, a muted explanation and an optional coral action ("Turn it back on"). Used for a lock that is off. Never a filled banner.

### Navigation
None beyond the platform's own: the session's state picks the screen. iPhone uses a navigation stack for Home → New session / Join, with inline titles and swipe-back; Android uses Material's small top app bar and system Back. Session screens carry a display-face title in the content instead of a bar.

### Shield
On Android, the full-screen "Instagram is checked in" with your torn ticket, a cream "Close Instagram" and a secondary "Hand back my ticket". On iPhone the system template: ground background, your numbered ticket as the icon, cream title, muted subtitle, cream "OK" button with an ink label, cream "Hand back my ticket".

## Do's and Don'ts

### Do:
- **Do** give every person a ticket with their number, and show their state on the stub rather than in a badge.
- **Do** keep the tear the only authored motion, and let it happen to every ticket at once.
- **Do** use cream for the single main action on a screen, with ink text.
- **Do** say "hand back my ticket" for releasing and "checked in" for locked apps.
- **Do** use the platform's own controls, navigation, dialogs and text styles.

### Don't:
- **Don't** use a padlock as the hero, a countdown ring, or a grey avatar list for people.
- **Don't** put icons in decorative circles or lay results out as stat tiles.
- **Don't** fill cards, banners or backgrounds with coral; coral is ticket stock.
- **Don't** use brass for anything that is not a warning or a stamp.
- **Don't** set buttons, rows or body text in the condensed face.
- **Don't** fake paper with grain, gloss or shadows.
