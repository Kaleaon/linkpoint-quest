# M6 step 315 — mute-list / friend-list status lines fit whole

Landed Dec 13, 2026. Remote:
55dbbafa29467705ca269929823ab081ce0d528f.

## Why this step

Survey first: step 314 fitted the teleport-lure /
teleport-request status lines and named the other
panels' status lines next. The mute-list and
friend-list panels still clipped their status to
its prefix: status type holds 85 chars across
the full 1024 px panel, while the status embeds
grid-supplied, uncapped names — UNMUTED names the
muted entry, REMOVED and TAP AGAIN TO REMOVE name
the friend. The tail that clipped was the very
name the wearer was being told about. There is no
free row under the status line to wrap onto. Group
powers / script-question pick stay passed over, and
Asset Blacklist waits on Joe.

## What landed

- Both status lines draw at step 267's
  `centredTextScale` fitted scale for the full panel
  width from base type 2, capped at that scale's span
  width, the smaller glyphs vertically centred on the
  status row — the shape the teleport status already
  uses (step 314). A line of 85 chars or fewer draws
  exactly as before. At the default panel a 160-char
  line fits whole at scale 1 (170 held); a line longer
  than scale 1 holds still clips to its prefix at the
  draw. The status and error colours are unchanged at
  either scale. Titles, rows and buttons are
  untouched. The friend-list panel's now-unused
  `max` import goes; the mute-list panel keeps its
  (the detail label cap still uses it).
- No new state to clear: the scale derives at
  render. No wire/trunk/SEAM change.

## Verification

ProbeHarness section 369 (10 checks, harness 4427
total; no older check re-pinned): the long mute
status tail drawing whole at the stepped-down scale,
the stepped-down mute status staying centred inside
the panel, the short mute status unchanged, a long
mute error status fitting whole in the error
colour, the same four for the friend-list panel,
both statuses clipping only at the scale-1
floor at the half panel, and the 160-char fit with
the 85/86-char step-down boundary. The section lives
in tools/ProbeHarnessMuteFriendStatusRow.kt, compiled
beside ProbeHarness.kt by verify.sh, like sections
332–368 (the harness file class is at the JVM
class-size limit; sections 333–369 ride one
dispatcher call). Fixed verify.sh exit 0 "M2 verify
OK" (see the session note for the run), warnings
pre-existing.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: group-invite /
group-members status lines fit whole, step 316
(docs/M6-GROUP-INVITE-MEMBERS-STATUS-ROW-FIT.md); group powers /
script-question pick stay passed over.
