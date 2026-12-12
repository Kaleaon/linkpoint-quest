# M6 step 284 — area-search rows fit whole

Landed Dec 12, 2026. Remote: see the docs follow-up
commit on top of the step commit.

## Why this step

Survey first: steps 263–283 fitted the reader /
inventory / group / conversation titles, the group
title label, the inventory / group / profile /
teleport / area-search status lines, the notice-send
ATTACHED label, and the inventory, friend,
transactions, group-notices, objects and
group-members rows. The area-search result rows
still clipped to their prefix: the list is 928 px
wide at the default panel and holds 77 chars at line
type (scale 2), while a quoted 60-char object name
+ " - Prim #1234 - 12 m" already runs to 82 chars,
its hidden form to 91, and an unnamed hit's quoted
60-char hover text ("Mesh #1234 \"...\" - 12 m
(HIDDEN)") to 89. Names and hover text are the
grid's own uncapped text, so the tail that clipped
was the distance and the HIDDEN mark — how far the
hit is and whether it is derendered, before opening
the inspector. There is no free row under a list row
to wrap onto. Group powers / script-question pick
stay passed over, and Asset Blacklist waits on Joe.

## What landed

- Each area-search result row (named and unnamed
  hits alike, bright or hidden-dim) draws at step
  267's `centredTextScale` fitted scale for the list
  width from base type 2, capped at that scale's
  span width, the smaller glyphs vertically
  centred in the row's pitch. At the default panel
  a 139-char row fits whole at scale 1 (154 held);
  a row of 77 chars or fewer draws exactly as
  before; a row longer than scale 1 holds still
  clips to its prefix at the draw.
- No new state to clear: the scale derives at
  render. No wire/trunk/SEAM change.

## Verification

ProbeHarness section 338 (10 checks, harness 4117
total; no older check re-pinned): the long row's
distance tail drawing whole, a stepped-down row
staying left-aligned inside the list, the short row
unchanged, the distance tail drawing whole against
a distanceless twin, a short row under a long row
keeping line type, the hidden row's HIDDEN tail
fitting dim, the unnamed hit's HIDDEN tail fitting,
the half panel clipping only at the scale-1 floor,
a 139-char row fitting whole at scale 1, and the
77/78-char step-down boundary. The section lives in
tools/ProbeHarnessAreaSearchRow.kt, compiled beside
ProbeHarness.kt by verify.sh, like sections
332–337 (the harness file class is at the JVM
class-size limit). Fixed verify.sh exit 0
"M2 verify OK" (see the session note for the run),
warnings pre-existing.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — group powers /
script-question pick stay passed over.
