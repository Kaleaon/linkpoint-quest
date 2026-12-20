# M6 step 572 — ledger amounts refuse Int overflow

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `784f9eae9cc220ddc2b881e1dbf16a36cecf6d3f`
(local `fc4cb6057441debb518c4c317fde33ac66e6d99a`,
tree `352809f08319206f482f0f0495b4a30e2028e988`
verified local = remote).

## The gap

Steps 569-571 surveyed shell numeric
conversions that saturate or wrap.
Re-surveying Int negation / abs /
summation over wire values found the
Transactions ledger (step 147)
genuinely unsafe — its amounts are
the grid's unbounded wire Ints:

- An outgoing `MoneyBalanceReply`
  amount of `Int.MIN_VALUE` negated
  to itself (`-Int.MIN_VALUE ==
  Int.MIN_VALUE`), so a payment out
  recorded as a huge negative signed
  amount and fed the spent total as
  a gain.
- `abs(Int.MIN_VALUE)` stayed
  negative, so the row text read
  "-L$ -2147483648".
- The earned / spent totals summed
  in Int: two settled 2,000,000,000
  entries wrapped the summary to a
  negative earned figure, and `net`
  (earned - spent) overflowed the
  same way.

## The fix

Shell-owned only (`VrTransactions.kt`,
`VrLedgerExternal.kt`), no trunk
change, so no SEAM entry is owed:

- `signedAmount` is Long. The wire
  amount widens before it is negated,
  so every signed wire amount —
  including +2147483648 for an
  outgoing `Int.MIN_VALUE` — is exact.
- `TransactionTotals.earned` /
  `spent` / `net` are Long; the sums
  are exact for every reachable
  ledger (each entry is one wire Int,
  the entry count is list-bounded).
- The stored-ledger parser reads the
  amount with `toLong()`: pre-572
  stored Int amounts parse unchanged,
  and a past-Int amount round-trips.
- Ordinary amounts, rows and
  summaries are bit-for-bit.

Safe and left alone: `balanceAfter`
(a wire Int, displayed only, never
summed or negated), pay validation
(bounded by the balance), the sit
tenths formatter (step 571).

## Verification

Harness section 626
(`tools/ProbeHarnessLedgerAmountOverflow.kt`),
8 checks, 7306 total; verify.sh list
updated. UNVERIFIED-ON-DEVICE.

Next: the classified/pick position
text's `roundToLong()` saturation
(a finite coordinate past the Long
range reads a guessed
9223372036854775807 m); first Quest
run; HOME/reload and Asset Blacklist
only if Joe wants; DRM preparation
not taken.
