# M6 step 273 — profile status line fits whole

Landed Dec 12, 2026. Remote:
382a94835ac2da6d32db111759ed280b9f8c5440.

## Why this step

Survey first: steps 263–272 fitted the reader,
inventory, group/member-name and conversation titles,
the group title label and the inventory + group-titles
+ group-roles + group-notices + group-membership
status lines. The profile view's status line still
clipped to its centred prefix at status type (base
scale 2, 85 chars at the default panel). The
resident-pay apply line ("PAY L$ <amount> TO <peer> -
<memo>") carries the typed memo, up to the 254-char
PAY_MEMO cap, so the memo's tail was the first thing
lost — exactly what a confirmation exists to show.
The lure offer line likewise carries the typed
message. The view's other statuses are fixed strings
or carry only a name. There is no free row under the
status to wrap onto. Group powers / script-question
pick stay passed over, and Asset Blacklist waits on
Joe.

## What landed

- The profile renderer draws the status at step
  267's `centredTextScale` fitted scale for the panel
  width from base type 2, capped at that scale's span
  width, the smaller glyphs vertically centred in the
  old status line height. At the default panel a
  158-char pay-apply status fits whole at scale 1
  (170 held); a short status draws exactly as before;
  a max-memo status (273 chars with a short peer
  name) still clips to its prefix at the scale-1
  floor.
- No new state to clear: the scale derives at render.
  No wire/trunk/SEAM change.

## Verification

ProbeHarness section 327 (10 checks, harness 4007
total; no older check re-pinned): short/empty status
at status type, the step-down boundaries (85 stays,
86 steps down), a 158-char pay-apply status fitting
whole, a max-memo pay-apply status clipping only at
the scale-1 floor, the render drawing a long status's
tail centred in its line, a stepped-down status
staying centred on the panel, the short status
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
