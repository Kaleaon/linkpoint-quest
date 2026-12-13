# M6 step 328 — object-inspector detail lines fit whole

Landed Dec 13, 2026. Remote: (filled in by the
follow-up docs commit).

## Why this step

Survey first: step 327 named the object inspector's
NAME / OWNER / GROUP detail lines next — they still
clipped to their prefix. Each names grid-supplied,
uncapped text, while the rows' area holds only 77
chars at line type at the default panel, so a long
object, owner or group name lost its tail on the
very detail the wearer opened to read it. There is
no free row under any of them to wrap onto — the
DESCRIPTION label, the next field and the perms
rows start there. The PERMS / SALE / EVERYONE /
NEXT OWNER / GROUP PERMS / BASE PERMS lines are
short fixed lines and the DESCRIPTION already wraps
whole, paged and filtered (step 250), so none of
those can clip. Group powers / script-question pick
stay passed over, and Asset Blacklist waits on Joe.

## What landed

- Those three lines draw at step 267's
  `centredTextScale` fitted scale from base type 2
  over the 927 px rows' width, capped at that
  scale's span width, the smaller glyphs
  vertically centred in the line pitch: the shape
  the membership detail's NAME line (step 327)
  already uses. A line of 77 chars or fewer draws
  exactly as before. At the default panel a
  100-char line fits whole at scale 1 (154 held
  across the rows' area); a line longer than scale
  1 holds still clips to its prefix at the draw.
  The fixed lines below GROUP, the DESCRIPTION and
  its label keep line type untouched. Titles, rows
  and buttons are untouched.
- No new state to clear: the scale derives at
  render. No wire/trunk/SEAM change.

## Verification

ProbeHarness section 382 (10 checks, harness 4557
total; no older check re-pinned): the long NAME /
OWNER / GROUP tails drawing whole at the
stepped-down scale, the stepped-down NAME staying
inside the rows' area, the short lines unchanged,
real 100-char NAME / OWNER / GROUP lines fitting
whole, the fixed lines below GROUP keeping line
type, clipping only at the scale-1 floor at the
half panel, and the 100-char fit with the 77/78
step-down boundaries. The section lives in
tools/ProbeHarnessObjectInspectDetailRow.kt,
compiled beside ProbeHarness.kt by verify.sh, like
sections 332–381 (the harness file class is at the
JVM class-size limit; sections 333–382 ride one
dispatcher call). Fixed verify.sh exit 0 "M2 verify
OK" (see the session note for the run), warnings
pre-existing.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first; group powers /
script-question pick stay passed over.
