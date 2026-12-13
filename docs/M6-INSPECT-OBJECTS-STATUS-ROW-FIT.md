# M6 step 322 — inspector / objects status lines fit whole

Landed Dec 13, 2026. Remote:
083a7142f6258c52cab35888a214544c41375981.

## Why this step

Survey first: step 321 fitted the transactions
summary / status lines and named the inspect / pay /
give / objects / notecard / script / task-contents
statuses next. The pay status was checked and
passed over: its longest line, the apply line
("PAY L$ <amount> TO <name>"), holds a 63-char
object name and a ten-digit amount inside the
85 chars status type holds at the default panel.
The inspector and objects statuses still clipped
to their prefix: both quote the typed filter query
(up to 63 chars) with the matched / total counts,
so a long query's counts tail clipped. There is
no free row under either line to wrap onto.
Group powers / script-question pick stay passed
over, and Asset Blacklist waits on Joe.

## What landed

- Both status lines draw at step 267's
  `centredTextScale` fitted scale from base type 2
  over the full panel width, capped at that
  scale's span width, the smaller glyphs
  vertically centred on the status row: the shape
  the transactions status (step 321) and the
  move-folder status (step 319) already use. A
  status of 85 chars or fewer draws exactly as
  before. At the default panel a 100-char status
  fits whole at scale 1 (170 held across the
  panel); a status longer than scale 1 holds
  still clips to its prefix at the draw. The
  status / error colours are unchanged at either
  scale. Titles, rows and buttons are untouched.
  Both files keep their `max` import (the title
  caps still use it).
- No new state to clear: the scale derives at
  render. No wire/trunk/SEAM change.

## Verification

ProbeHarness section 376 (10 checks, harness 4497
total; no older check re-pinned): the long
inspector status tail drawing whole at the
stepped-down scale, the stepped-down status
staying centred inside the panel, the short status
unchanged, a real 63-char-query description-filter
status fitting whole, the same four for the
objects status (a real 63-char-query objects
filter status), both lines clipping only at the
scale-1 floor at the half panel, and the 100-char
fits with the 85/86 step-down boundaries. The
section lives in
tools/ProbeHarnessInspectObjectsStatusRow.kt,
compiled beside ProbeHarness.kt by verify.sh, like
sections 332–375 (the harness file class is at the
JVM class-size limit; sections 333–376 ride one
dispatcher call). Fixed verify.sh exit 0 "M2 verify
OK" (see the session note for the run), warnings
pre-existing.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — pay status passed
over (its longest line fits); the other panels'
clipped lines still clip the same way (give /
notecard / script / task-contents statuses among
them); group powers / script-question pick stay
passed over.
