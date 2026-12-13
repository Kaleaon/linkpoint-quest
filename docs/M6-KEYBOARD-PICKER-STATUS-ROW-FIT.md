# M6 step 317 — keyboard / attachment-picker status lines fit whole

Landed Dec 13, 2026. Remote:
9b9f6a75ec59a9fe4a419409961ea4dc898c9d0b.

## Why this step

Survey first: step 316 fitted the group-invite /
group-members status lines and named the other
panels' status lines next. The VR keyboard and
the attachment-point picker still clipped their
status to its prefix: status type holds 85 chars
across the full 1024 px panel, while the status
embeds uncapped text — the keyboard status is
the form/login status (the grid's login result,
FILLED IN naming the account); the picker status
is the inventory status (FILTER quotes the query,
WEARING / MOVED name the item and folder). The
tail that clipped was the very name the wearer
was being told about. There is no free row under
the status line to wrap onto. Group powers /
script-question pick stay passed over, and Asset
Blacklist waits on Joe.

## What landed

- Both status lines draw at step 267's
  `centredTextScale` fitted scale for the full panel
  width from base type 2, capped at that scale's span
  width, the smaller glyphs vertically centred on the
  status row — the shape the group-invite status
  already uses (step 316). A line of 85 chars or
  fewer draws exactly as before. At the default panel
  a 160-char line fits whole at scale 1 (170 held); a
  line longer than scale 1 holds still clips to its
  prefix at the draw. The status and error colours
  are unchanged at either scale. Titles, rows, keys
  and buttons are untouched. Both files keep their
  `max` import (other caps still use it).
- No new state to clear: the scale derives at
  render. No wire/trunk/SEAM change.

## Verification

ProbeHarness section 371 (10 checks, harness 4447
total; no older check re-pinned): the long
keyboard status tail drawing whole at the
stepped-down scale, the stepped-down keyboard
status staying centred inside the panel, the short
keyboard status unchanged, a long keyboard error
status fitting whole in the error colour, the
same four for the attachment-point picker, both
statuses clipping only at the scale-1 floor at the
half panel, and the 160-char fit with the 85/86-char
step-down boundary. The section lives in
tools/ProbeHarnessKeyboardPickerStatusRow.kt,
compiled beside ProbeHarness.kt by verify.sh, like
sections 332–370 (the harness file class is at the
JVM class-size limit; sections 333–371 ride one
dispatcher call). Fixed verify.sh exit 0 "M2 verify
OK" (see the session note for the run), warnings
pre-existing.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: radar /
script-dialog status lines fit whole, step 318
(docs/M6-RADAR-SCRIPT-DIALOG-STATUS-ROW-FIT.md); group powers /
script-question pick stay passed over.
