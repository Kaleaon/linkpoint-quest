# M6 step 298 — teleport-history rows fit whole

Landed Dec 12, 2026. Remote:
ab3089e828924c90256123b6b0744dbb1f38138c.

## Why this step

Survey first: steps 263–297 fitted the reader /
inventory / group / conversation titles, the group
title label, the inventory / group / profile /
teleport / area-search status lines, the notice-send
ATTACHED label, and the inventory, friend-list,
transactions, group-notices, objects, group-members,
area-search, task-contents, offer, friend-request,
IM, group, teleport-lure, group-invite, event-search,
group-search, place-search, people-search, landmark
and mute-list rows. The teleport-history rows still
clipped to their prefix: the list is 927 px wide at
the default panel and holds 77 chars at line type
(scale 2), while a region name plus its coordinates
(" - 128, 128, 30") runs well past that. The region
is the grid's own uncapped text, so the tail that
clipped was the coordinates — the spot the row would
refill, before tapping it. There is no free row under
a list row to wrap onto. Chat log lines were passed
over: step 260 already wraps them whole. Group
powers / script-question pick stay passed over, and
Asset Blacklist waits on Joe.

## What landed

- Each teleport-history row draws at step 267's
  `centredTextScale` fitted scale for the list width
  from base type 2, capped at that scale's span
  width, the smaller glyphs vertically centred in
  the row's pitch. At the default panel a 139-char
  row fits whole at scale 1 (154 held); a row of 77
  chars or fewer draws exactly as before; a row
  longer than scale 1 holds still clips to its
  prefix at the draw. The bright row colouring is
  unchanged at either scale. The empty / no-matches
  hints are untouched.
- No new state to clear: the scale derives at
  render. No wire/trunk/SEAM change.

## Verification

ProbeHarness section 352 (10 checks, harness 4257
total; no older check re-pinned): the long row's
tail drawing whole, a stepped-down row staying
left-aligned inside the list, the short row
unchanged, the tail drawing whole against a shorter
twin, a short row under a long row keeping line
type, the empty and no-matches hints unchanged, the
half panel clipping only at the scale-1 floor, a
139-char row fitting whole at scale 1, and the
77/78-char step-down boundary. The section lives in
tools/ProbeHarnessTeleportHistoryRow.kt, compiled
beside ProbeHarness.kt by verify.sh, like sections
332–351 (the harness file class is at the JVM
class-size limit; sections 333–352 ride one
dispatcher call). Fixed verify.sh exit 0 "M2 verify
OK" (see the session note for the run), warnings
pre-existing.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — attachment-point
picker and inventory move/give rows still clip the
same way; group powers / script-question pick stay
passed over.
