# M6 step 319 — script-question / move-folder status lines fit whole

Landed Dec 13, 2026. Remote:
ca38977ae6c8abe407fd3308c16bf86b46650cdf.

## Why this step

Survey first: step 318 fitted the radar /
script-dialog status lines and named the other
panels' status lines next. Sit was checked and
passed over — its status is only short fixed
strings, never near the clip. The script-question
panel and the shared move-folder picker still
clipped their status to its prefix: status type
holds 85 chars across the full 1024 px panel,
while the status embeds uncapped text — question
MUTED names the object; the picker FILTER quotes
the query and its move / copy / picture
confirmations name the item and folder. The tail
that clipped was the very name the wearer was
being told about. There is no free row under the
status line to wrap onto. Group powers /
script-question pick stay passed over, and Asset
Blacklist waits on Joe.

## What landed

- Both status lines draw at step 267's
  `centredTextScale` fitted scale for the full panel
  width from base type 2, capped at that scale's span
  width, the smaller glyphs vertically centred on the
  status row — the shape the script-dialog status
  already uses (step 318). A line of 85 chars or
  fewer draws exactly as before. At the default panel
  a 160-char line fits whole at scale 1 (170 held);
  a line longer than scale 1 holds still clips to
  its prefix at the draw. The status and error
  colours are unchanged at either scale. Titles,
  rows and buttons are untouched. Both files keep
  their `max` import (other caps still use it).
- No new state to clear: the scale derives at
  render. No wire/trunk/SEAM change.

## Verification

ProbeHarness section 373 (10 checks, harness 4467
total; no older check re-pinned): the long
script-question status tail drawing whole at the
stepped-down scale, the stepped-down status staying
centred inside the panel, the short status
unchanged, a long error status fitting whole in
the error colour, the same four for the move-folder
picker, both statuses clipping only at the scale-1
floor at the half panel, and the 160-char fit with
the 85/86-char step-down boundary. The section lives
in tools/ProbeHarnessQuestionMoveStatusRow.kt,
compiled beside ProbeHarness.kt by verify.sh, like
sections 332–372 (the harness file class is at the
JVM class-size limit; sections 333–373 ride one
dispatcher call). Fixed verify.sh exit 0 "M2 verify
OK" (see the session note for the run), warnings
pre-existing.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — sit passed over
(short fixed status strings only); the other
panels' status lines still clip the same way;
group powers / script-question pick stay passed
over.
