# M6 step 330 — membership rows fit whole

Landed Dec 13, 2026. Remote:
6dedc7640dfc0b5b167cc0ddcefd8becade6fc7b.

## Why this step

Survey first: step 329 named the remaining
`take(maxChars)` sites mostly wrapped message lines
/ short fixed lines, to check each for a genuinely
overflowing grid-supplied line. The membership list
row is one: the list area holds only 77 chars at
line type at the default panel (928 px), while the
group name is grid-supplied and uncapped and the
(CHAT) / (ACTIVE) marks ride after it, so a long
name lost its tail — and the marks with it — on the
very row the wearer taps to open that group. Step
327 fitted the membership detail's NAME line; the
list row was the same shape missed. There is no
free row under it to wrap onto — the next group's
row starts there. The empty hint is a short fixed
line; the script-dialog button labels fit their
24-byte llDialog cap inside the 25-char cell, and
the detail labels carry counts only. Group powers
/ script-question pick stay passed over, and Asset
Blacklist waits on Joe.

## What landed

- Each membership row draws at step 267's
  `centredTextScale` fitted scale from base type 2
  over the 928 px list span, capped at that scale's
  span width, the smaller glyphs vertically centred
  in the row pitch: the shape the radar rows (step
  329) already use. A row of 77 chars or fewer draws
  exactly as before. At the default panel a 109-char
  row (a 100-char name plus its ACTIVE mark) fits
  whole at scale 1 (154 held across the list area);
  a row longer than scale 1 holds still clips to
  its prefix at the draw, never past the list area.
  Rows keep the bright value colour at either scale.
  The title, empty hint, buttons and status line
  are untouched.
- No new state to clear: the scale derives at
  render. No wire/trunk/SEAM change.

## Verification

ProbeHarness section 384 (10 checks, harness 4577
total; no older check re-pinned): the long row
tail drawing whole at the stepped-down scale,
staying inside the list area, the short row
unchanged, a long row keeping its (CHAT) / (ACTIVE)
marks, a second long row stepping down in its own
pitch, a real 154-char row fitting whole, the
empty hint keeping line type, clipping only at the
scale-1 floor at the half panel, the 154-char fit
with the 77/78 step-down boundaries, and a row
past the floor clipping to the same prefix. The
section lives in tools/ProbeHarnessMembershipRow.kt,
compiled beside ProbeHarness.kt by verify.sh, like
sections 332–383 (the harness file class is at the
JVM class-size limit; sections 333–384 ride one
dispatcher call). Fixed verify.sh (see the session
note for the run), warnings pre-existing.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first; group powers /
script-question pick stay passed over.
