# M6 step 285 — task-contents rows fit whole

Landed Dec 12, 2026. Remote: 8f234ed0
(step), docs follow-up on top.

## Why this step

Survey first: steps 263–284 fitted the reader /
inventory / group / conversation titles, the group
title label, the inventory / group / profile /
teleport / area-search status lines, the notice-send
ATTACHED label, and the inventory, friend,
transactions, group-notices, objects, group-members
and area-search rows. The task-contents rows still
clipped to their prefix: the list is 928 px wide at
the default panel and holds 77 chars at line type
(scale 2), while a 60-char item name + " (LSL
Script)" + " (DELETE?)" already runs to 83 chars,
and a 70-char name's type label alone to 83. Item
names are the grid's own uncapped text, so the tail
that clipped was the type label and the pending
mark — what the item is and whether it stands picked
for copy / move / delete, or playing, before tapping
it. There is no free row under a list row to wrap
onto. Group powers / script-question pick stay
passed over, and Asset Blacklist waits on Joe.

## What landed

- Each task-contents row (bright or dim, marked or
  not) draws at step 267's `centredTextScale` fitted
  scale for the list width from base type 2, capped
  at that scale's span width, the smaller glyphs
  vertically centred in the row's pitch. At the
  default panel a 139-char row fits whole at scale 1
  (154 held); a row of 77 chars or fewer draws
  exactly as before; a row longer than scale 1 holds
  still clips to its prefix at the draw.
- No new state to clear: the scale derives at
  render. No wire/trunk/SEAM change.

## Verification

ProbeHarness section 339 (10 checks, harness 4127
total; no older check re-pinned): the long row's
DELETE tail drawing whole, a stepped-down row
staying left-aligned inside the list, the short row
unchanged, the DELETE tail drawing whole against an
unmarked twin, a short row under a long row keeping
line type, the dim row's DELETE tail fitting dim,
the playing animation's PLAYING tail fitting, the
half panel clipping only at the scale-1 floor, a
139-char row fitting whole at scale 1, and the
77/78-char step-down boundary. The section lives in
tools/ProbeHarnessTaskContentsRow.kt, compiled beside
ProbeHarness.kt by verify.sh, like sections
332–338 (the harness file class is at the JVM
class-size limit). Fixed verify.sh exit 0
"M2 verify OK" (see the session note for the run),
warnings pre-existing.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — group powers /
script-question pick stay passed over.
