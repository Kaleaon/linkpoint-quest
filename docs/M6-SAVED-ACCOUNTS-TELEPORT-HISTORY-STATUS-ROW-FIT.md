# M6 step 326 — saved-accounts / teleport-history status lines fit whole

Landed Dec 13, 2026. Remote:
ffd8fe35fa7d3ce52c6e16fde8eeb07fecc03e8d.

## Why this step

Survey first: step 325 fitted the group-search /
group-notice-send status lines and named
saved-accounts / teleport-history next. Both still
clipped to their prefix: each quotes the typed
filter query (up to 63 chars) with the matched /
total counts — and saved-accounts' forget statuses
name the account — so a long query's counts tail
clipped at the 85 chars status type holds at the
default panel. There is no free row under either
line to wrap onto. The remaining clipped statuses
(sit / pay / people-search / texture-preview /
friend-rights) are short fixed strings only, so
nothing there can clip; group powers /
script-question pick stay passed over, and Asset
Blacklist waits on Joe.

## What landed

- Both status lines draw at step 267's
  `centredTextScale` fitted scale from base type 2
  over the full panel width, capped at that
  scale's span width, the smaller glyphs
  vertically centred on the status row: the shape
  the group-search / group-notice-send statuses
  (step 325) already use. A status of 85 chars or
  fewer draws exactly as before. At the default
  panel a 100-char status fits whole at scale 1
  (170 held across the panel); a status longer
  than scale 1 holds still clips to its prefix at
  the draw. The status / error colours are
  unchanged at either scale. Titles, rows and
  buttons are untouched. Both files keep their
  `max` import (the title caps still use it).
- No new state to clear: the scale derives at
  render. No wire/trunk/SEAM change.

## Verification

ProbeHarness section 380 (10 checks, harness 4537
total; no older check re-pinned): the long
saved-accounts status tail drawing whole at the
stepped-down scale, the stepped-down status
staying centred inside the panel, the short status
unchanged, a real 63-char-query saved-accounts
filter status fitting whole, the same four for the
teleport-history status (a real 63-char-query
teleport-history filter status), both lines
clipping only at the scale-1 floor at the half
panel, and the 100-char fits with the 85/86
step-down boundaries. The section lives in
tools/ProbeHarnessSavedAccountsTeleportHistoryStatusRow.kt,
compiled beside ProbeHarness.kt by verify.sh, like
sections 332–379 (the harness file class is at the
JVM class-size limit; sections 333–380 ride one
dispatcher call). Fixed verify.sh exit 0 "M2 verify
OK" (see the session note for the run), warnings
pre-existing.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — the clipped-status
series is now done (sit / pay / people-search /
texture-preview / friend-rights / capture passed
over short); group powers / script-question pick
stay passed over.
