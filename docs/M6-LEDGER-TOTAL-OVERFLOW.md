# M6 step 574 — ledger totals refuse Long overflow

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `1d215077a368b0212cb3d3a3380085ea073c300b`
(local `a119940caa6f5d9a7976bec5fe9b898c63bbb4c5`,
tree `ded80ad031c811e8e1576b86284856bd77809aed`
verified local = remote).

## The gap

Steps 565-573 surveyed shell numeric
conversions that saturate or wrap.
Step 572 widened the Transactions
ledger's signed amount and totals from
Int to Long and its stored parser to
`toLong()`, so a stored amount now
stands at full Long width — and the
Long-width remainder of that survey
was still unsafe:

- Two large settled stored entries
  wrapped the earned (or spent) Long
  sum to the opposite sign: earned
  read negative, a guessed total.
- Negating a stored `Long.MIN_VALUE`
  for the spent side wrapped to
  itself, so spent read
  -9223372036854775808.
- `abs(Long.MIN_VALUE)` stayed
  negative in the row text, which
  read "-L$ -9223372036854775808".
- Net (`earned - spent`) had no
  guard at all; ledger-minted sides
  are non-negative so their
  difference fits, but the totals
  value itself accepted sides whose
  difference wraps.

Wire amounts never reach this (the
wire amount is an Int, widened
exactly in step 572); the stored
ledger is the unbounded producer.

## The fix

Shell-owned only (`VrTransactions.kt`),
no trunk change, so no SEAM entry is
owed:

- Earned/spent accumulate with
  `Math.addExact`; a side no Long
  holds is null — the summary reads
  "EARNED L$ -" / "SPENT L$ -", the
  existing absent form — while the
  other side and the count still
  stand. A stored `Long.MIN_VALUE`
  makes spent absent (its magnitude
  has no Long).
- Net is exact-or-absent
  (`Math.subtractExact`, null when
  either side is absent or the
  difference does not fit).
- The row magnitude is the amount's
  digits as text, exact for every
  amount including `Long.MIN_VALUE`.
- Ordinary amounts, totals, rows and
  the summary are bit-for-bit;
  `Long.MAX_VALUE` alone still totals
  and nets exact.

Safe and left alone: wire amounts
(Int, widened before negation, step
572), `balanceAfter` (wire Int,
displayed only), pay validation
(bounded by the balance), and the
stored parser itself (past-Int
round-trip is step 572's deliberate
behaviour — the totals now refuse
what they cannot hold instead of
the parser dropping the row).

## Verification

Harness section 628
(`tools/ProbeHarnessLedgerTotalOverflow.kt`),
8 checks, 7322 total; verify.sh list
updated. UNVERIFIED-ON-DEVICE.

Next: first Quest run; HOME/reload and
Asset Blacklist only if Joe wants; DRM
preparation not taken.
