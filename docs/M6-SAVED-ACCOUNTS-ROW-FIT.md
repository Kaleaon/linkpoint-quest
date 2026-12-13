# M6 step 304 — saved-accounts rows fit whole

Landed Dec 13, 2026. Remote:
a44e4025ee42212064fed5103f031c58645f1889.

## Why this step

Survey first: steps 263–303 fitted the reader /
inventory / group / conversation titles, the group
title label, the inventory / group / profile /
teleport / area-search status lines, the notice-send
ATTACHED label, and the inventory, friend-list,
transactions, group-notices, objects, group-members,
area-search, task-contents, offer, friend-request,
IM, group, teleport-lure, group-invite, event-search,
group-search, place-search, people-search, landmark,
mute-list, teleport-history, move-folder,
give-recipient, group-title, friend-rights and
teleport-request rows. The saved-accounts list rows
still clipped to their prefix: the list is 927 px
wide at the default panel and holds 77 chars at line
type (scale 2), while a row — the avatar name exactly
as typed at login, uncapped, plus " @ <grid>", plus
" (FORGET?)" while the forget arm holds the account
pending — runs well past that. The tail that clipped
was the grid (which grid the account logs into) and
the forget mark (which account the confirming tap
would forget), on the very list the wearer picks
from. There is no free row under a list row to wrap
onto. Group powers / script-question pick stay
passed over, and Asset Blacklist waits on Joe.

## What landed

- Each saved-accounts list row draws at step 267's
  `centredTextScale` fitted scale for the list width
  from base type 2, capped at that scale's span
  width, the smaller glyphs vertically centred in
  the row's pitch. At the default panel a 139-char
  row fits whole at scale 1 (154 held); a row of 77
  chars or fewer draws exactly as before; a row
  longer than scale 1 holds still clips to its
  prefix at the draw. The bright row colour is
  unchanged at either scale. The empty-list line,
  title, footer and status line are untouched.
- No new state to clear: the scale derives at
  render. No wire/trunk/SEAM change.

## Verification

ProbeHarness section 358 (10 checks, harness 4317
total; no older check re-pinned): the long row's
grid tail drawing whole, a stepped-down row staying
left-aligned inside the list, the short row
unchanged, the tail drawing whole against a shorter
twin, a short row under a long row keeping line
type, a pending long row keeping its forget mark
whole, a stepped-down row keeping its bright
colour, the half panel clipping only at the scale-1
floor, a 139-char row fitting whole at scale 1, and
the 77/78-char step-down boundary. The section lives
in tools/ProbeHarnessSavedAccountsRow.kt, compiled
beside ProbeHarness.kt by verify.sh, like sections
332–357 (the harness file class is at the JVM
class-size limit; sections 333–358 ride one
dispatcher call). Fixed verify.sh exit 0 "M2 verify
OK" (see the session note for the run), warnings
pre-existing.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: group-roles
rows fit whole, step 305
(docs/M6-GROUP-ROLES-ROW-FIT.md); group powers /
script-question pick stay passed over.
