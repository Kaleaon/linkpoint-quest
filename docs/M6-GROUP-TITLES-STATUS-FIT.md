# M6 step 269 — group-titles status line fits whole

Landed Dec 12, 2026. Remote:
c616d8750987a64f48dbf50e5c302752b64edf82.

## Why this step

Survey first: steps 263–268 fitted the reader,
inventory, group/member-name and conversation titles,
the group title label and the inventory status line.
The group-title picker's status line still clipped to
its centred prefix at status type (base scale 2, 85
chars at the default panel). "TITLE SET - <title>"
carries the shown title, up to 254 chars, so the
title's tail was the first thing lost — exactly what
the status exists to confirm. The picker's other
statuses are fixed ("COULD NOT LOAD", "NOT
CONNECTED"), inside the 85 held. There is no free row
under the status to wrap onto. Group powers /
script-question pick stay passed over, and Asset
Blacklist waits on Joe.

## What landed

- The title-picker renderer draws the status at step
  267's `centredTextScale` fitted scale for the panel
  width from base type 2, capped at that scale's span
  width, the smaller glyphs vertically centred in the
  old status line height. At the default panel a
  158-char title-set status fits whole at scale 1
  (170 held); a short status draws exactly as before;
  a max-length title's status (266 chars) still clips
  to its prefix at the scale-1 floor.
- No new state to clear: the scale derives at render.
  No wire/trunk/SEAM change.

## Verification

ProbeHarness section 323 (10 checks, harness 3967
total; no older check re-pinned): short/empty status
at status type, the step-down boundaries (85 stays,
86 steps down), a 158-char title-set status fitting
whole, a max-length title status clipping only at
the scale-1 floor, the render drawing a long
status's tail centred in its line, a stepped-down
status staying centred on the panel, the short
status unchanged, a long error status still red, no
status drawing nothing, and the half panel clipping
only at the scale-1 floor (status type is already
scale 1 there). Fixed verify.sh: first run all ten
PASS (3967 PASS, no FAIL) but a runtime restart
killed it during the Android compile; rerun exit 0
"M2 verify OK" (~17 min), warnings pre-existing.
verify.sh header updated.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — group powers /
script-question pick stay passed over.
