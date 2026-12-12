# M6 step 267 — group title label fits whole

Landed Dec 12, 2026. Remote:
d79a8d6e256caf27822e0633be2e7b591253c1b0.

## Why this step

Survey first: steps 263–266 fitted the reader,
inventory, group/member-name and conversation
titles. The remaining name-bearing centred text was
a button label: the group detail's TITLE button
names the title currently shown — "TITLE: <title>",
the title up to 254 characters (step 75's role-title
cap) — centred unclipped at value type in a button
928 px wide at the default panel, which holds 51.
A long shown title ran off both button edges and
off the panel; its middle and tail were lost.
Fixed-word and count titles/labels already fit and
stay exact. Group powers / script-question pick
stay passed over, and Asset Blacklist waits on Joe.

## What landed

- `centredTextScale` in PanelPixels.kt: step 266's
  centred fit generalised to a base type (the title
  fit now delegates at base 4, unchanged), stepped
  down while the text is longer than the span holds,
  floor 1, using the centred draw's own width math.
- The membership detail renderer draws the TITLE
  label at the fitted scale for the button's width,
  capped at that scale's span width, vertically
  re-centred. At the default panel a 63-char shown
  title (70 with the prefix) fits whole at scale 2
  (77 held); a 254-char title clips only at the
  scale-1 floor (154 held); a short label draws
  exactly as before.
- No new state to clear: the scale derives at
  render. No wire/trunk/SEAM change.

## Verification

ProbeHarness section 321 (10 checks, harness 3947
total; no older check re-pinned): short/empty label
at value type, a 63-char shown title fitting whole,
the step-down boundaries, the 254-char floor, the
title fit still starting at title type, the detail
render drawing a long title's tail inside the
button and nothing outside it, a stepped-down label
staying centred, the short label unchanged, no label
drawing nothing, and a half-panel render.
Fixed verify.sh: exit 0 "M2 verify OK" first run
(~18 min), all ten PASS, warnings pre-existing.
verify.sh header updated.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — group powers /
script-question pick stay passed over.
