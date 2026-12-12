# M6 step 274 — teleport status line fits whole

Landed Dec 12, 2026. Remote:
104908620050031979cd669f4514a045794e90aa.

## Why this step

Survey first: steps 263–273 fitted the reader,
inventory, group/member-name and conversation titles,
the group title label and the inventory + group-titles
+ group-roles + group-notices + group-membership +
profile status lines. The teleport view's status line
still clipped to its centred prefix at status type
(base scale 2, 85 chars at the default panel). The
grid's TeleportProgress message and TeleportFailed
reason ride this line unbounded, and the landmark
send line carries a 63-char label plus the fresh-login
warning (108 chars) — so clipping lost the tail,
exactly what a failure reason exists to show. There
is no free row under the status to wrap onto. The
same status also draws on the landmark / place-search
/ event-search sub-views, which still clip (the
inventory view already fits, step 268). Group powers
/ script-question pick stay passed over, and Asset
Blacklist waits on Joe.

## What landed

- The teleport renderer draws the status at step
  267's `centredTextScale` fitted scale for the panel
  width from base type 2, capped at that scale's span
  width, the smaller glyphs vertically centred in the
  old status line height. At the default panel a
  158-char teleport-failed status and the 108-char
  landmark send line fit whole at scale 1 (170 held);
  a short status draws exactly as before; a status
  longer than scale 1 holds still clips to its prefix
  at the draw.
- Renderer doc comment updated. No new state to
  clear: the scale derives at render. No
  wire/trunk/SEAM change.

## Verification

ProbeHarness section 328 (10 checks, harness 4017
total; no older check re-pinned): short/empty status
at status type, the step-down boundaries (85 stays,
86 steps down), a 158-char teleport-failed status
fitting whole, the 108-char landmark send line
fitting whole, the render drawing a long status's
tail centred in its line, a stepped-down status
staying centred on the panel, the short status
unchanged, a long error status still red, no status
drawing nothing, and the half panel clipping only at
the scale-1 floor. Fixed verify.sh exit 0 "M2 verify
OK" first run, warnings pre-existing. verify.sh
header updated.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece next
run's call, survey first — group powers /
script-question pick stay passed over.
