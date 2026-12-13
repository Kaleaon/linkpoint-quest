# M6 step 321 — transactions summary / status lines fit whole

Landed Dec 13, 2026. Remote: (filled in by the
follow-up docs commit).

## Why this step

Survey first: step 320 fitted the area-search /
objects header lines and named the other panels'
clipped lines next. The people / group search
statuses were checked and passed over — short fixed
strings only ("ALREADY A MEMBER", "TYPE NAME", the
no-id refusals). The transactions view still clipped
both its lines to their prefix: the summary band
beside FILTER holds 52 chars at line type across
its 624 px at the default panel, while the earned /
spent / count strip runs past that once the amounts'
digits add up (a seven-digit earned total with a
six-digit spent total and a three-digit count is
54), so the count tail clipped; and the status line
holds 85 chars at status type, while the filter
status quotes the typed query (up to 63 chars) with
the matched / listed counts, so a long query's
counts tail clipped. There is no free row under
either line to wrap onto. Group powers /
script-question pick stay passed over, and Asset
Blacklist waits on Joe.

## What landed

- Both lines draw at step 267's `centredTextScale`
  fitted scale from base type 2 — the summary over
  the band width, the status over the full panel
  width — capped at that scale's span width, the
  smaller glyphs vertically centred in the band /
  on the status row: the shape the objects header
  (step 320) and the move-folder status (step 319)
  already use. A summary of 52 chars or fewer and
  a status of 85 or fewer draw exactly as before.
  At the default panel a 100-char line fits whole
  at scale 1 on either line (104 held in the band,
  170 across the panel); a line longer than scale
  1 holds still clips to its prefix at the draw.
  The label / status colours are unchanged at
  either scale. Title, rows and buttons are
  untouched. The file keeps its `max` import (the
  title cap still uses it).
- No new state to clear: the scale derives at
  render. No wire/trunk/SEAM change.

## Verification

ProbeHarness section 375 (10 checks, harness 4487
total; no older check re-pinned): the long summary
tail drawing whole at the stepped-down scale, the
stepped-down summary staying centred inside the
band, the short summary unchanged, a real
large-amount summary fitting whole, the same four
for the status line (a real 63-char-query filter
status), both lines clipping only at the scale-1
floor at the half panel, and the 100-char fits with
the 52/53 and 85/86 step-down boundaries. The
section lives in
tools/ProbeHarnessTransactionsSummaryRow.kt,
compiled beside ProbeHarness.kt by verify.sh, like
sections 332–374 (the harness file class is at the
JVM class-size limit; sections 333–375 ride one
dispatcher call). Fixed verify.sh exit 0 "M2 verify
OK" (see the session note for the run), warnings
pre-existing.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — people / group
search statuses passed over (short fixed strings
only); the other panels' clipped lines still clip
the same way; group powers / script-question pick
stay passed over.
