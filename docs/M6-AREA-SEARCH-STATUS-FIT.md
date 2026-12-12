# M6 step 276 — area-search status lines fit whole

Landed Dec 12, 2026. Remote: (filled in by the docs
follow-up commit).

## Why this step

Survey first: steps 263–275 fitted the reader /
inventory / group / conversation titles, the group
title label, and the inventory / group / profile /
teleport status lines. The area-search status still
clipped to the centred prefix at status type (base
scale 2, 85 chars at the default panel). Its done
line carries the typed description — capped at 127
chars — inside `SEARCH DESC "..."` plus the scope
suffix, up to ~147 chars, so clipping lost the tail
of exactly what the wearer typed, on both the search
form and the results (the same status draws on
both). The name / owner done lines (63-char caps)
and the capped filter line fit inside 85 and stay
exact. There is no free row under either status to
wrap onto. Group powers / script-question pick stay
passed over, and Asset Blacklist waits on Joe.

## What landed

- The area-search form and results renderers draw
  the status at step 267's `centredTextScale` fitted
  scale for the panel width from base type 2, capped
  at that scale's span width, the smaller glyphs
  vertically centred in the old status line height.
  At the default panel the longest done line
  (~147 chars) fits whole at scale 1 (170 held); a
  short status draws exactly as before; a status
  longer than scale 1 holds still clips to its
  prefix at the draw.
- Renderer doc comment updated. No new state to
  clear: the scale derives at render. No
  wire/trunk/SEAM change.

## Verification

ProbeHarness section 330 (10 checks, harness 4037
total; no older check re-pinned): each of the two
renders drawing a long status's tail centred in its
line, a stepped-down status staying centred on the
panel, each short status unchanged, a long error
status still red, no status drawing nothing, the
half panel clipping only at the scale-1 floor, the
longest done line fitting whole at scale 1, and a
name done line staying at status type. Fixed
verify.sh exit 0 "M2 verify OK", warnings
pre-existing, header updated.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — group powers /
script-question pick stay passed over.
