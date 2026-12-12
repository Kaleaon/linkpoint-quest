# M6 step 268 — inventory status line fits whole

Landed Dec 12, 2026. Remote:
8fb472e4d64b13862e54a7009b29b9d6b1f2bc25.

## Why this step

Survey first: steps 263–267 fitted the reader,
inventory, group/member-name and conversation titles
and the group title label. The inventory view's status
line still clipped to its centred prefix at status type
(base scale 2, 85 chars at the default panel). The
two-name confirmations overflow it — "MOVED <name> TO
<folder>", "COPIED <name> TO <folder>", "GAVE <name> TO
<recipient>" (item/folder/recipient names up to 63
each, so up to ~137 chars) and "WEARING <name> @
<point>" — and the destination/recipient on the tail
was the first thing lost, exactly what the status
exists to confirm. There is no free row under the
status to wrap onto. The move/copy/give pickers' own
status lines carry only fixed strings ("NOT CONNECTED",
"PICK THE DESTINATION FOLDER", …) plus the capped
filter line (query capped at 63, ~83 with its counts),
inside the 85 held, so they stay exact. Group powers /
script-question pick stay passed over, and Asset
Blacklist waits on Joe.

## What landed

- The inventory renderer draws the status at step 267's
  `centredTextScale` fitted scale for the panel width
  from base type 2, capped at that scale's span width,
  the smaller glyphs vertically centred in the old
  status line height. At the default panel a 137-char
  two-name status fits whole at scale 1 (170 held); a
  short status draws exactly as before; a status longer
  than even scale 1 holds still clips to its prefix.
- No new state to clear: the scale derives at render.
  No wire/trunk/SEAM change.

## Verification

ProbeHarness section 322 (10 checks, harness 3957
total; no older check re-pinned): short/empty status at
status type, the step-down boundaries (85 stays, 86
steps down), a 137-char two-name status fitting whole,
the give and wear confirmations fitting whole, the
render drawing a long status's tail centred in its
line, a stepped-down status staying centred on the
panel, the short status unchanged, a long error status
still red, no status drawing nothing, and the half
panel clipping only at the scale-1 floor (status type
is already scale 1 there). Fixed verify.sh: first run
all ten PASS + 1 unrelated connect flake, rerun all ten
PASS + a different unrelated connect flake, third run
exit 0 "M2 verify OK", warnings pre-existing.
verify.sh header updated.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — group powers /
script-question pick stay passed over.
