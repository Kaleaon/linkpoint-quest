# M6 step 341 — buy label fits whole

Landed Dec 14, 2026. Remote: a5f4c48e.

## Why this step

Survey of the remaining bare centred labels after
step 340 fitted the group-pay button: the object
inspector's BUY button drew its label bare at value
type. The price is a wire Int, so "BUY L$ <price>?"
runs to 18 chars (19 for a negative), while the
quartered button (BUY + TAKE COPY + PAY) holds only
12 chars at value type at the default panel and the
thirded button 16 — a six-digit listing already ran
past both quarter edges, and the maximum well past.
The price the wearer is about to pay was clipped by
its own button, worst exactly while the arm is
pending and the label carries the confirm's price.

Surveyed and dropped, verified against their
sources: the halved BUY button (451 px holds 25 at
value type, past the 19-char negative maximum — the
fit is a no-op there), the inspector's SALE row line
(26 chars at most inside its 77-char row), and the
audio panel's media/music status lines (fixed words
from mediaRowStatus / parcelMusicStatusLine, longest
"VIDEO - NOT PLAYED" / "LOADING STREAM...").

## What landed

- The BUY label steps down via `centredTextScale`
  from base type 3 over the button width, capped at
  that scale's span and vertically centred in the
  button. A label the button already holds (12 chars
  or fewer in the quarter, 16 in the third) draws
  exactly as before; the 18-char maximum stands
  whole at scale 2 in the quarter, which holds 18,
  and the 19-char negative maximum at scale 1.
- No new state, no wire/trunk change, so no SEAM
  entry is owed.

## Verification

ProbeHarness section 395 (10 checks, harness 4687
total): the maximum price stepping down with head
and tail whole on a rendered quartered panel, the
quarter 12/13 and third 16/17 boundaries, the halved
button proven bounded, a short price unchanged, two
maximum prices staying distinct, the negative
maximum at the scale-1 floor, and the SALE-row /
audio-line drops proven bounded. The section lives
in tools/ProbeHarnessBuyLabelFit.kt, compiled beside
ProbeHarness.kt by verify.sh, like sections 332–394.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — remaining
take(maxChars) sites are wrapped lines / short fixed
lines; the halved BUY button, the SALE row and the
audio status lines are now proven bounded.
