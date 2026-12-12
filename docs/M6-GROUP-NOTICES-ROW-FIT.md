# M6 step 281 — group-notices row fits whole

Landed Dec 12, 2026. Remote: (filled in by the docs
follow-up commit).

## Why this step

Survey first: steps 263–280 fitted the reader /
inventory / group / conversation titles, the group
title label, the inventory / group / profile /
teleport / area-search status lines, the notice-send
ATTACHED label, and the inventory, friend and
transactions rows. The group-notices list rows still
clipped to their prefix: the list is 928 px wide at
the default panel and holds 77 chars at line type
(scale 2), while a 50-char subject + " - " + a
20-char sender + " (2026-01-01)" already runs to 86
chars. The tail that clipped was the date, and a
longer subject lost the sender with it — the two
facts that tell the wearer who sent a notice and
when, before opening it. There is no free row under
a list row to wrap onto. Group powers /
script-question pick stay passed over, and Asset
Blacklist waits on Joe.

## What landed

- Each group-notices row draws at step 267's
  `centredTextScale` fitted scale for the list
  width from base type 2, capped at that scale's
  span width, the smaller glyphs vertically
  centred in the row's pitch. At the default panel
  a 129-char row fits whole at scale 1 (154 held);
  a row of 77 chars or fewer draws exactly as
  before; a row longer than scale 1 holds still
  clips to its prefix at the draw. Every row stays
  bright.
- No new state to clear: the scale derives at
  render. No wire/trunk/SEAM change.

## Verification

ProbeHarness section 335 (10 checks, harness 4087
total; no older check re-pinned): the long row's
date tail drawing whole, a stepped-down row staying
left-aligned inside the list, the short row
unchanged, a long subject's sender fitting, the
date drawing whole against a shorter twin, a short
row under a long row keeping line type, a very
long subject's tail fitting, the half panel
clipping only at the scale-1 floor, a 129-char row
fitting whole at scale 1, and the 77/78-char
step-down boundary. The section lives in
tools/ProbeHarnessGroupNoticesRow.kt, compiled
beside ProbeHarness.kt by verify.sh, like sections
332–334 (the harness file class is at the JVM
class-size limit). Fixed verify.sh exit 0
"M2 verify OK", warnings pre-existing.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — group powers /
script-question pick stay passed over.
