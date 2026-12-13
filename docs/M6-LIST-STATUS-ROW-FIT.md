# M6 step 312 — IM / group list status lines fit whole

Landed Dec 13, 2026. Remote: (filled in by the
follow-up docs commit).

## Why this step

Survey first: step 311 fitted the shared chat
renderer's status and typing lines and named the IM /
group list status lines next. Both list views still
clipped their status to its prefix: status type holds
85 chars across the full 1024 px panel, while the
status embeds grid-supplied, uncapped names — the
filter status names the query, FOLLOWING / NO
POSITION name the peer, LEAVING / MUTED name the
group, SAVED names the export file. The tail that
clipped was the very name the wearer was being told
about. (The thread / session views already fit via
step 311's shared renderer; only the two list views
drew their own status line.) There is no free row
under the status line to wrap onto. Group powers /
script-question pick stay passed over, and Asset
Blacklist waits on Joe.

## What landed

- Both list status lines draw at step 267's
  `centredTextScale` fitted scale for the full panel
  width from base type 2, capped at that scale's span
  width, the smaller glyphs vertically centred on the
  status row — the shape the chat status already uses
  (step 311). A line of 85 chars or fewer draws
  exactly as before. At the default panel a 160-char
  line fits whole at scale 1 (170 held); a line longer
  than scale 1 holds still clips to its prefix at the
  draw. The status and error colours are unchanged at
  either scale. Titles, rows and buttons are
  untouched.
- No new state to clear: the scale derives at
  render. No wire/trunk/SEAM change.

## Verification

ProbeHarness section 366 (10 checks, harness 4397
total; no older check re-pinned): the long IM list
status tail drawing whole at the stepped-down scale,
the stepped-down IM status staying centred inside the
panel, the short IM status unchanged, a long IM error
status fitting whole in the error colour, the same
four for the group list, both list statuses clipping
only at the scale-1 floor at the half panel, and the
160-char fit with the 85/86-char step-down boundary.
The section lives in
tools/ProbeHarnessListStatusRow.kt, compiled beside
ProbeHarness.kt by verify.sh, like sections 332–365
(the harness file class is at the JVM class-size
limit; sections 333–366 ride one dispatcher call).
Fixed verify.sh exit 0 "M2 verify OK" (see the
session note for the run), warnings pre-existing.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — the other panels'
status lines still clip the same way; group powers /
script-question pick stay passed over.
