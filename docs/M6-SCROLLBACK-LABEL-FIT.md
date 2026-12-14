# M6 step 342 — scrollback label fits whole

Landed Dec 14, 2026. Remote: 75f235c2.

## Why this step

Survey of the remaining bare centred labels after
step 341 fitted the BUY button: the conversation
views' scrollback page label was drawn bare at line
type, centred in the 216 px band right of FILTER
(18 chars at line type at the default panel). The
page count runs over wrapped rows (step 260), not
log lines, and the shell caps neither sender nor
text length, so "(50/50) PAGE 100/100" — 20 chars —
ran bare under FILTER and NEXT, which clip nothing.
The filtered maximum, 34 chars with 50-line counts
and an Int-maximum page count, stands whole at
scale 1, which holds 36 in the band.

Surveyed and dropped, verified against their
sources: the no-FILTER scrollback band (448 px
holds 37 at line type, past the 26-char Int-maximum
"PAGE n/n" — the fit is a no-op there), the
saved-accounts title (accounts cap at 5, so
"SAVED ACCOUNTS (5/5)" is 20 chars inside a 42-char
title row), the teleport LURES/REQUESTS/HISTORY
badges (counts cap at 99+, longest "REQUESTS (99+)"
14 chars inside a 25-char half-button), and the
group-invite FEE line (an Int, longest
"FEE: L$ 2147483647" 18 chars inside its 77-char
detail row).

## What landed

- The scrollback label steps down via
  `centredTextScale` from line type 2 over its band
  (216 px with FILTER, 448 px without, at the
  default panel), capped at that scale's span and
  vertically centred in the row. A label the band
  already holds (18 chars or fewer with FILTER)
  draws exactly as before; longer labels stand
  whole at scale 1 instead of running under the
  neighbouring buttons.
- No new state, no wire/trunk change, so no SEAM
  entry is owed.

## Verification

ProbeHarness section 396 (10 checks, harness 4697
total): 100 pages stepping down whole, the 18/19
boundary, a short label unchanged, long head and
tail whole on a rendered panel, two long labels
staying distinct, the filtered maximum at the
scale-1 floor, and the no-FILTER band,
saved-accounts title, teleport badges and invite
FEE line proven bounded. The section lives in
tools/ProbeHarnessScrollbackLabelFit.kt, compiled
beside ProbeHarness.kt by verify.sh, like sections
332–395.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — remaining
take(maxChars) sites are wrapped lines / short fixed
lines; the no-FILTER scrollback band, the
saved-accounts title, the teleport badges and the
invite FEE line are now proven bounded.
