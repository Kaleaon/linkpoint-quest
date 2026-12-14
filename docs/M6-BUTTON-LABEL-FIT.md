# M6 step 339 — button labels fit whole

Landed Dec 14, 2026. Remote: bc422685.

## Why this step

Survey of the remaining fixed-scale text after step
338 fitted the uncapped list titles: the two dynamic
button labels still lost or overflowed their tails.

- The script-dialog button grid clipped each grid
  label to its cell's 25-char prefix at line type.
  llDialog caps its own labels at 24 bytes, but the
  wire label is a Variable 1 string and the queue
  caps only the button count, never a label's length,
  so a longer grid label lost its tail — and two
  buttons sharing that prefix read identical on the
  very view the wearer answers from.
- The object-pay preset buttons drew bare at value
  type with no clip: the cell holds 12 chars at the
  default panel, while a grid preset amount is a
  positive Int, so "L$ " plus ten digits (13 chars)
  ran a character past both cell edges.

Surveyed and dropped, verified against their
sources: the object-pay CUSTOM label (the draft caps
at PAY_AMOUNT_MAX_LENGTH = 9, so the label tops out
at 20 chars inside its 51-char row), the SEND label
("PAY L$ " plus an Int, 17 chars on the full-width
band), and the fixed band/footer button labels.

## What landed

- Dialog button labels step down via
  `centredTextScale` from base type 2 over the cell
  width, capped at that scale's span and vertically
  centred in the cell. A label of 25 chars or fewer
  draws exactly as before; a longer one fits whole
  to 50 at scale 1, clipping only at that floor.
- Object-pay preset labels step down via
  `centredTextScale` from base type 3 over the cell
  width. A label of 12 chars or fewer draws exactly
  as before; the 13-char maximum stands whole at
  scale 2.
- No new state, no wire/trunk change, so no SEAM
  entry is owed.

## Verification

ProbeHarness section 393 (10 checks, harness 4667
total): a 40-char dialog label's tail standing whole
at the stepped-down scale on a rendered panel, a
short label unchanged at line type, the llDialog
24-char size unchanged, the 25/26 boundary and the
50-char floor, two same-prefix labels staying
distinct, the preset maximum stepping down with its
tail whole on a rendered panel, a short preset
unchanged, and the CUSTOM/SEND drops proven bounded.
The section lives in
tools/ProbeHarnessButtonLabelFit.kt, compiled beside
ProbeHarness.kt by verify.sh, like sections 332–392.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — remaining
take(maxChars) sites are wrapped lines / short fixed
lines; capped-log titles, sit lines and the pay
CUSTOM/SEND labels are now proven bounded.
