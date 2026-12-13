# M6 step 324 — script / task-contents status lines fit whole

Landed Dec 13, 2026. Remote: (filled in by the
follow-up docs commit).

## Why this step

Survey first: step 323 fitted the give-recipient /
notecard status lines and named the script /
task-contents statuses next. Both still clipped to
their prefix: each quotes the typed filter query
(up to 63 chars) with the matched / listed counts,
so a long query's counts tail clipped at the 85
chars status type holds at the default panel.
There is no free row under either line to wrap
onto. Group powers / script-question pick stay
passed over, and Asset Blacklist waits on Joe.

## What landed

- Both status lines draw at step 267's
  `centredTextScale` fitted scale from base type 2
  over the full panel width, capped at that
  scale's span width, the smaller glyphs
  vertically centred on the status row: the shape
  the give / notecard statuses (step 323) already
  use. A status of 85 chars or fewer draws exactly
  as before. At the default panel a 100-char status
  fits whole at scale 1 (170 held across the
  panel); a status longer than scale 1 holds
  still clips to its prefix at the draw. The
  status / error colours are unchanged at either
  scale. Titles, rows and buttons are untouched.
  The task-contents file keeps its `max` import
  (the title cap still uses it); the script
  panel's `max` import is removed (the status clip
  was its only use).
- No new state to clear: the scale derives at
  render. No wire/trunk/SEAM change.

## Verification

ProbeHarness section 378 (10 checks, harness 4517
total; no older check re-pinned): the long script
status tail drawing whole at the stepped-down
scale, the stepped-down status staying centred
inside the panel, the short status unchanged, a
real 63-char-query script filter status fitting
whole, the same four for the task-contents status
(a real 63-char-query task-contents filter
status), both lines clipping only at the scale-1
floor at the half panel, and the 100-char fits
with the 85/86 step-down boundaries. The section
lives in tools/ProbeHarnessScriptTaskStatusRow.kt,
compiled beside ProbeHarness.kt by verify.sh, like
sections 332–377 (the harness file class is at the
JVM class-size limit; sections 333–378 ride one
dispatcher call). Fixed verify.sh exit 0 "M2 verify
OK" (see the session note for the run), warnings
pre-existing.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — the other panels'
clipped lines still clip the same way
(texture-preview / group-search /
group-notice-send / friend-rights /
saved-accounts / teleport-history statuses among
them; sit / pay / people-search / capture passed
over short); group powers / script-question pick
stay passed over.
