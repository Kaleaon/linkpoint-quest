# M6 step 329 — radar rows fit whole

Landed Dec 13, 2026. Remote: (filled in by the
follow-up docs commit).

## Why this step

Survey first: step 328 named the remaining
`take(maxChars)` sites mostly wrapped message lines
/ short fixed lines, to check each for a genuinely
overflowing grid-supplied line. The radar row is
one: the name area beside the OFFER / REQUEST
buttons holds only 20 chars at line type at the
default panel (240 px), while the resident name is
grid-supplied and uncapped, so a long name lost
its tail — and the distance after it — on the very
row the wearer taps to IM that resident. There is
no free row under it to wrap onto — the next
resident's row starts there. The header and
NO MATCHES are short fixed lines. Group powers /
script-question pick stay passed over, and Asset
Blacklist waits on Joe.

## What landed

- Each radar row draws at step 267's
  `centredTextScale` fitted scale from base type 2
  over the 240 px name-area span, capped at that
  scale's span width, the smaller glyphs
  vertically centred in the row pitch: the shape
  the inspector detail lines (step 328) already
  use. A row of 20 chars or fewer draws exactly as
  before. At the default panel a 37-char row (a
  30-char name plus its distance) fits whole at
  scale 1 (40 held across the name area); a row
  longer than scale 1 holds still clips to its
  prefix at the draw, never under either button.
  Resolved rows keep the value colour, unresolved
  the dim label colour, at either scale. The
  header, plot, buttons and status line are
  untouched.
- No new state to clear: the scale derives at
  render. No wire/trunk/SEAM change.

## Verification

ProbeHarness section 383 (10 checks, harness 4567
total; no older check re-pinned): the long row
tail drawing whole at the stepped-down scale,
staying inside the name area, the short row
unchanged, an unresolved long row keeping its dim
colour, a second long row stepping down in its
own pitch, a real 40-char row fitting whole, the
header keeping line type, clipping only at the
scale-1 floor at the half panel, the 40-char fit
with the 20/21 step-down boundaries, and a row
past the floor clipping to the same prefix. The
section lives in tools/ProbeHarnessRadarRow.kt,
compiled beside ProbeHarness.kt by verify.sh, like
sections 332–382 (the harness file class is at the
JVM class-size limit; sections 333–383 ride one
dispatcher call). Fixed verify.sh (see the session
note for the run), warnings pre-existing.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first; group powers /
script-question pick stay passed over.
