# M6 step 271 — group-notices status line fits whole

Landed Dec 12, 2026. Remote:
a63917823cba97647c80831902192a2421d52ddd.

## Why this step

Survey first: steps 263–270 fitted the reader,
inventory, group/member-name and conversation titles,
the group title label and the inventory + group-titles
+ group-roles status lines. The group-notices view's
status line still clipped to its centred prefix at
status type (base scale 2, 85 chars at the default
panel). The sent confirmation ("SENT — <subject>")
carries the notice subject the wearer typed, which no
cap bounds, so the subject's tail was the first thing
lost — exactly what a confirmation exists to show. The
view's other statuses are fixed, the capped filter
line (63-char query), or TAKEN/DECLINED plus a 63-char
item name, inside the 85 held. There is no free row
under the status to wrap onto. Group powers /
script-question pick stay passed over, and Asset
Blacklist waits on Joe.

## What landed

- The notices renderer draws the status at step 267's
  `centredTextScale` fitted scale for the panel width
  from base type 2, capped at that scale's span width,
  the smaller glyphs vertically centred in the old
  status line height. At the default panel a 158-char
  sent-subject status fits whole at scale 1 (170
  held); a short status draws exactly as before; a
  longer subject still clips to its prefix at the
  scale-1 floor.
- No new state to clear: the scale derives at render.
  No wire/trunk/SEAM change.

## Verification

ProbeHarness section 325 (10 checks, harness 3987
total; no older check re-pinned): short/empty status
at status type, the step-down boundaries (85 stays,
86 steps down), a 158-char sent-subject status
fitting whole, a longer sent-subject status clipping
only at the scale-1 floor, the render drawing a long
status's tail centred in its line, a stepped-down
status staying centred on the panel, the short status
unchanged, a long error status still red, no status
drawing nothing, and the half panel clipping only at
the scale-1 floor (status type is already scale 1
there). Fixed verify.sh exit 0 "M2 verify OK" first
run, warnings pre-existing. verify.sh header updated.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece next
run's call, survey first — group powers /
script-question pick stay passed over.
