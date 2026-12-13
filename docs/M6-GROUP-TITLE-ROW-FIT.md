# M6 step 301 — group-title rows fit whole

Landed Dec 12, 2026. Remote: (filled in by the
follow-up docs commit).

## Why this step

Survey first: steps 263–300 fitted the reader /
inventory / group / conversation titles, the group
title label, the inventory / group / profile /
teleport / area-search status lines, the notice-send
ATTACHED label, and the inventory, friend-list,
transactions, group-notices, objects, group-members,
area-search, task-contents, offer, friend-request,
IM, group, teleport-lure, group-invite, event-search,
group-search, place-search, people-search, landmark,
mute-list, teleport-history, move-folder and
give-recipient rows. The group-title picker rows
still clipped to their prefix: the list is 927 px
wide at the default panel and holds 77 chars at line
type (scale 2), while a group title plus the shown
row's " (TITLE)" mark runs well past that. The title
is the grid's own uncapped text, so the tail that
clipped was the mark — the part that says which
title is already shown, before tapping a row to set
it. There is no free row under a list row to wrap
onto. Friend-rights rows still clip the same way and
are next. Group powers / script-question pick stay
passed over, and Asset Blacklist waits on Joe.

## What landed

- Each group-title row draws at step 267's
  `centredTextScale` fitted scale for the list width
  from base type 2, capped at that scale's span
  width, the smaller glyphs vertically centred in
  the row's pitch. At the default panel a 139-char
  row fits whole at scale 1 (154 held); a row of 77
  chars or fewer draws exactly as before; a row
  longer than scale 1 holds still clips to its
  prefix at the draw. The shown row's dim colouring
  and the other rows' bright colouring are unchanged
  at either scale. The loading / empty / no-matches
  hints are untouched.
- No new state to clear: the scale derives at
  render. No wire/trunk/SEAM change.

## Verification

ProbeHarness section 355 (10 checks, harness 4287
total; no older check re-pinned): the long row's
tail drawing whole, a stepped-down row staying
left-aligned inside the list, the short row
unchanged, the tail drawing whole against a shorter
twin, a short row under a long row keeping line
type, the loading and empty hints unchanged, a
stepped-down shown row keeping its dim colour, the
half panel clipping only at the scale-1 floor, a
139-char row fitting whole at scale 1, and the
77/78-char step-down boundary. The section lives in
tools/ProbeHarnessGroupTitleRow.kt, compiled
beside ProbeHarness.kt by verify.sh, like sections
332–354 (the harness file class is at the JVM
class-size limit; sections 333–355 ride one
dispatcher call). Fixed verify.sh exit 0 "M2 verify
OK" (see the session note for the run), warnings
pre-existing.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — friend-rights rows
still clip the same way; group powers /
script-question pick stay passed over.
