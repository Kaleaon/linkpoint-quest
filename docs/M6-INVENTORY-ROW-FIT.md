# M6 step 278 — inventory row fits whole

Landed Dec 12, 2026. Remote:
cd07967c78ab336b99631924b8b02283159894bf.

## Why this step

Survey first: steps 263–277 fitted the reader /
inventory / group / conversation titles, the group
title label, the inventory / group / profile /
teleport / area-search status lines, and the
notice-send ATTACHED label. The inventory list rows
still clipped to their prefix: the list is 928 px
wide at the default panel and holds 77 chars at
line type (scale 2), while a 63-char item name —
the viewer's name cap — plus its type label already
runs to 78 (" (Calling Card)", the longest label),
and a pending mark takes the row to 88
(" (RENAME?)", likewise DELETE? / PLAYING). The
tail that clipped was exactly the type and the
pending mark the wearer is about to confirm with a
second tap. There is no free row under a list row
to wrap onto. Group powers / script-question pick
stay passed over, and Asset Blacklist waits on Joe.

## What landed

- Each inventory row draws at step 267's
  `centredTextScale` fitted scale for the list
  width from base type 2, capped at that scale's
  span width, the smaller glyphs vertically
  centred in the row's pitch. At the default panel
  an 88-char row fits whole at scale 1 (154 held);
  a row of 77 chars or fewer draws exactly as
  before; a row longer than scale 1 holds still
  clips to its prefix at the draw. Folder rows fit
  the same way and stay bright; item rows stay dim.
- No new state to clear: the scale derives at
  render. No wire/trunk/SEAM change.

## Verification

ProbeHarness section 332 (10 checks, harness 4057
total; no older check re-pinned): the long row's
pending-mark tail drawing whole, a stepped-down
row staying left-aligned inside the list, the
short row unchanged, a long folder row fitting
bright, a pending-delete mark drawing whole, a
short row under a long row keeping line type, a
blank name still reading as its type, the half
panel clipping only at the scale-1 floor, an
88-char row fitting whole at scale 1, and the
77/78-char step-down boundary. The section lives
in tools/ProbeHarnessInventoryRow.kt, compiled
beside ProbeHarness.kt by verify.sh: the harness
file class hit the JVM class-size limit ("Class
too large: ProbeHarnessKt") with this section in
it, so new sections go in sibling files. Fixed
verify.sh exit 0 "M2 verify OK" (third run: the
first two died at harness compile on that class
limit, before any check ran; third clean),
warnings pre-existing.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — group powers /
script-question pick stay passed over.
