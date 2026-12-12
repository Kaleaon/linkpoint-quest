# M6 step 277 — notice-send ATTACHED label fits whole

Landed Dec 12, 2026. Remote:
6b7ea98dd13304686843c6d500eb6f25823cb2ef.

## Why this step

Survey first: steps 263–276 fitted the reader /
inventory / group / conversation titles, the group
title label, and the inventory / group / profile /
teleport / area-search status lines. The remaining
unfitted status lines carry only fixed words,
63-capped filter queries (81 chars with the FILTER
frame, inside the 85 status type holds), or names
inside 85, so they stay exact. The group-notice
composer's ATTACHED button still clipped its label
to the centred prefix: the button is 616 px wide at
the default panel and holds 34 chars at value type
(scale 3), while the picked item's name is
grid-supplied and uncapped in the shell, so any name
past 24 chars lost its tail — exactly the part that
tells two similarly-named items apart before sending.
There is no free row in the button to wrap onto.
Group powers / script-question pick stay passed
over, and Asset Blacklist waits on Joe.

## What landed

- The composer's answer-button draw takes a fitted
  label: the ATTACHED label draws at step 267's
  `centredTextScale` fitted scale for the button
  width from base type 3, capped at that scale's
  span width, the smaller glyphs vertically centred
  in the button. At the default panel a 63-char
  item name's 73-char label fits whole at scale 1
  (102 held); a name of 24 chars or fewer draws
  exactly as before; a label longer than scale 1
  holds still clips to its prefix at the draw.
  SEND / BACK / ATTACH ITEM / CLEAR are untouched.
- No new state to clear: the scale derives at
  render. No wire/trunk/SEAM change.

## Verification

ProbeHarness section 331 (10 checks, harness 4047
total; no older check re-pinned): the long label's
tail drawing centred in its button, a stepped-down
label staying centred, the short label unchanged,
no attachment still drawing the full-width ATTACH
ITEM band, CLEAR still drawing beside a long label,
a hovered long label still fitting, a blank name
staying at value type, the half panel clipping
only at the scale-1 floor, a 63-char name fitting
whole at scale 1, and the 24/25-char step-down
boundary. Fixed verify.sh exit 0 "M2 verify OK"
(third run: first hit one unrelated timing flake,
"connect falls back to GetMesh when GetMesh2 is
absent", all 10 new checks passing; second was
killed by a service restart during the Android
compile with the harness all-pass; third clean),
warnings pre-existing.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — group powers /
script-question pick stay passed over.
