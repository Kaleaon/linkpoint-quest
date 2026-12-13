# M6 step 320 — area-search / objects header lines fit whole

Landed Dec 13, 2026. Remote:
22bc932e803b5aa3e0bbffbcbbb2294ce7c751f0.

## Why this step

Survey first: step 319 fitted the script-question /
move-folder status lines and named the other panels'
status lines next. The offer / mute DETAIL labels
were checked and passed over — they carry only match
counts and page, past their 29-char span only at
~100k wrapped detail lines, never in practice. The
shared counts band's two header lines still clipped
to their prefix: the band beside FILTER holds 52
chars at line type across its 624 px at the default
panel, while the area-search query line joins the
typed name / owner / description filters with the
result count, and the objects counts line runs past
52 even at single-digit counts. The tail that
clipped was the later filters and count, and the
mesh / sculpt counts. There is no free row under
the band to wrap onto. Group powers /
script-question pick stay passed over, and Asset
Blacklist waits on Joe.

## What landed

- Both header lines draw at step 267's
  `centredTextScale` fitted scale for the band width
  from base type 2, capped at that scale's span
  width, the smaller glyphs vertically centred in
  the band — the shape both panels' status lines
  already use. A line of 52 chars or fewer draws
  exactly as before. At the default panel a 100-char
  line fits whole at scale 1 (104 held); a line
  longer than scale 1 holds still clips to its
  prefix at the draw. The label colour is unchanged
  at either scale. Titles, rows and buttons are
  untouched. Both files keep their `max` import
  (other caps still use it).
- No new state to clear: the scale derives at
  render. No wire/trunk/SEAM change.

## Verification

ProbeHarness section 374 (10 checks, harness 4477
total; no older check re-pinned): the long
area-search header tail drawing whole at the
stepped-down scale, the stepped-down header staying
centred inside the band, the short header unchanged,
a real three-filter query header fitting whole, the
same four for the objects counts header, both
headers clipping only at the scale-1 floor at the
half panel, and the 100-char fit with the 52/53-char
step-down boundary. The section lives in
tools/ProbeHarnessAreaObjectsHeaderRow.kt, compiled
beside ProbeHarness.kt by verify.sh, like sections
332–373 (the harness file class is at the JVM
class-size limit; sections 333–374 ride one
dispatcher call). Fixed verify.sh exit 0 "M2 verify
OK" (see the session note for the run), warnings
pre-existing.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — offer / mute DETAIL
labels passed over (counts/page only); the other
panels' clipped lines still clip the same way;
group powers / script-question pick stay passed
over.
