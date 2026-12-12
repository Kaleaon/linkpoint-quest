# M6 step 265 — group/member-name titles fit whole

Landed Dec 12, 2026. Remote:
4d5d5f25eb0da473b7f1c36fdd49b0b054b1e737.

## Why this step

Survey first: steps 263–264 fitted the reader and
inventory titles. Three titles carrying a person or
group name still clipped to the 42-char title-row
prefix: the role picker's "ROLES FOR <name>" plus
its counts/page (70 chars with a 35-char name), the
group-titles picker's "TITLES FOR <group>" plus
counts/page (64), and the notice composer's
"NEW NOTICE - <group>" (48). The counts riding the
tail were the first thing lost, and there is no
free row under the title to wrap onto. Fixed-word
titles already fit and stay exact. Group powers /
script-question pick stay passed over, and Asset
Blacklist waits on Joe.

## What landed

- The role-picker, group-titles and notice-composer
  renderers draw their titles at `panelTitleScale`
  (step 263), capped at that scale's row width. At
  the default panel the long forms fit whole at
  scale 2 (roles/titles) and scale 3 (notice); a
  short title draws exactly as before.
- `panelTitleScale`'s doc names these titles beside
  the readers/inventory. Unused titleScale locals
  removed in the two single-title renderers.
- No new state to clear: the scale derives at
  render. No wire/trunk/SEAM change.

## Verification

ProbeHarness section 319 (10 checks, harness 3927
total; no older check re-pinned): long forms
fitting whole, short titles at title type, each
renderer drawing a long name's tail past char 42,
a stepped-down title clearing the list area, a
short title unchanged, and a half-panel render.
Fixed verify.sh: first run two new-check fixture
expectations wrong (length 71 vs 70; scale-3 band)
plus two pre-existing connect flakes; fixed,
rerun exit 0 "M2 verify OK", all ten PASS,
warnings pre-existing. verify.sh header updated.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — group powers /
script-question pick stay passed over.
