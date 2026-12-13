# M6 step 307 — friend / group-invite detail lines fit whole

Landed Dec 13, 2026. Remote: (filled in by the
follow-up docs commit).

## Why this step

Survey first: steps 263–306 fitted the reader /
inventory / group / conversation titles, the group
title label, the inventory / group / profile /
teleport / area-search status lines, the notice-send
ATTACHED label, the inventory, friend-list,
transactions, group-notices, objects, group-members,
area-search, task-contents, offer, friend-request,
IM, group, teleport-lure, group-invite, event-search,
group-search, place-search, people-search, landmark,
mute-list, teleport-history, move-folder,
give-recipient, group-title, friend-rights,
teleport-request, saved-accounts and group-roles
rows, and the role-detail NAME / TITLE lines. The
friend-request detail's FROM line and the
group-invite detail's GROUP / FROM lines still
clipped to their prefix: both detail areas are
927 px wide at the default panel and hold 77 chars
at line type (scale 2), while the sender and group
names are grid-supplied, uncapped text and run well
past that. The tail that clipped was the end of the
very name the wearer opened the detail to read. The
messages below them already wrap whole; STATUS /
FEE / RIGHTS are short. There is no free row under
any of the three lines to wrap onto. The
teleport-lure and teleport-request detail FROM
lines clip the same way and are next. Group powers
/ script-question pick stay passed over, and Asset
Blacklist waits on Joe.

## What landed

- The friend detail's FROM line and the invite
  detail's GROUP / FROM lines draw at step 267's
  `centredTextScale` fitted scale for the detail
  width from base type 2, capped at that scale's
  span width, the smaller glyphs vertically
  centred in the line's pitch. At the default
  panel a 139-char line fits whole at scale 1
  (154 held); a line of 77 chars or fewer draws
  exactly as before; a line longer than scale 1
  holds still clips to its prefix at the draw.
  The bright value colour is unchanged at either
  scale. The MESSAGE labels / wrapped lines,
  STATUS, FEE, RIGHTS, titles, buttons and status
  lines are untouched.
- No new state to clear: the scale derives at
  render. No wire/trunk/SEAM change.

## Verification

ProbeHarness section 361 (10 checks, harness 4347
total; no older check re-pinned): the long friend
FROM tail drawing whole, a stepped-down FROM
staying left-aligned inside the detail, the short
FROM / MESSAGE label unchanged, a long GROUP
fitting whole while a short FROM keeps line type,
a long FROM fitting whole while a short GROUP
keeps line type, both long invite lines stepping
down while MESSAGE / FEE keep line type, a
stepped-down line keeping its bright colour, the
half panel clipping only at the scale-1 floor, a
139-char line fitting whole at scale 1, and the
77/78-char step-down boundary. The section lives
in tools/ProbeHarnessInviteDetailRow.kt, compiled
beside ProbeHarness.kt by verify.sh, like sections
332–360 (the harness file class is at the JVM
class-size limit; sections 333–361 ride one
dispatcher call). Fixed verify.sh exit 0 "M2 verify
OK" (see the session note for the run), warnings
pre-existing.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — teleport-lure and
teleport-request detail FROM lines still clip the
same way; group powers / script-question pick stay
passed over.
