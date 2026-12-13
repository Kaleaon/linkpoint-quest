# M6 step 316 — group-invite / group-members status lines fit whole

Landed Dec 13, 2026. Remote:
14f839bac4d0c2ab5751ce68803b31724445d2f2.

## Why this step

Survey first: step 315 fitted the mute-list /
friend-list status lines and named the other
panels' status lines next. The group-invite and
group-members panels still clipped their status to
its prefix: status type holds 85 chars across
the full 1024 px panel, while the status embeds
uncapped text — SAVED names the export file and
the filter line quotes the query on the invite
panel; TAP EJECT AGAIN TO EJECT and EJECTING name
the member on the members panel. The tail that
clipped was the very name the wearer was being
told about. There is no free row under the status
line to wrap onto. Group powers / script-question
pick stay passed over, and Asset Blacklist waits
on Joe.

## What landed

- Both status lines draw at step 267's
  `centredTextScale` fitted scale for the full panel
  width from base type 2, capped at that scale's span
  width, the smaller glyphs vertically centred on the
  status row — the shape the mute-list status already
  uses (step 315). A line of 85 chars or fewer draws
  exactly as before. At the default panel a 160-char
  line fits whole at scale 1 (170 held); a line longer
  than scale 1 holds still clips to its prefix at the
  draw. The status and error colours are unchanged at
  either scale. Titles, rows and buttons are
  untouched. Both panels keep their `max` import
  (other caps still use it).
- No new state to clear: the scale derives at
  render. No wire/trunk/SEAM change.

## Verification

ProbeHarness section 370 (10 checks, harness 4437
total; no older check re-pinned): the long
group-invite status tail drawing whole at the
stepped-down scale, the stepped-down group-invite
status staying centred inside the panel, the short
group-invite status unchanged, a long group-invite
error status fitting whole in the error colour, the
same four for the group-members panel, both
statuses clipping only at the scale-1 floor at the
half panel, and the 160-char fit with the 85/86-char
step-down boundary. The section lives in
tools/ProbeHarnessGroupInviteMembersStatusRow.kt,
compiled beside ProbeHarness.kt by verify.sh, like
sections 332–369 (the harness file class is at the
JVM class-size limit; sections 333–370 ride one
dispatcher call). Fixed verify.sh exit 0 "M2 verify
OK" (see the session note for the run), warnings
pre-existing.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: keyboard /
attachment-picker status lines fit whole, step 317
(docs/M6-KEYBOARD-PICKER-STATUS-ROW-FIT.md); group powers /
script-question pick stay passed over.
