# M6 step 145 — a payment we sent elsewhere, surfaced from VR

Dec 8, 2026 (remote 69b685f1f04dcbcd503ebc1dae3b6ff11db2c681). The step-48 balance doc's
still-owed "surfacing payment notices" closes in two
halves: the received half landed as step 49's pay line
("L$ 50 FROM Pyn"), and this step is the outgoing half.
Still UNVERIFIED-ON-DEVICE: first run on a Quest.

## What landed

- The pure-Kotlin `PayNotice.Sent` (`quest/xr/VrPay.kt`):
  a settled MoneyBalanceReply whose source is ourselves,
  whose destination is a real id that is not ourselves,
  and whose amount is positive, with no pending payment
  behind it — a gift sent from the flat viewer while in
  VR, a group-join fee, group dues the grid deducted —
  reads "PAID L$ 50 TO Pyn" on the flat status line, the
  confirmation line's own words. The pending match still
  wins for a payment this shell sent (a Confirmed, never
  a Sent), so the two cases can never swap identities.
- The destination's group flag rides the reply itself:
  `Incoming.MoneyBalance` now carries the TransactionInfo
  block's `isSourceGroup` / `isDestGroup` (defaulted
  false) — the vendored decode already read both bools in
  the base's order (type, source, IsSourceGroup,
  destination, IsDestGroup, amount, item) and dropped
  them; it now passes them through, so the shell tells a
  group party from a resident one without guessing from
  its own records. No wire change — the read order is the
  base's `MoneyTransaction` read field-for-field
  (`core/money/Money.kt`, `TransactionHistory.kt`: the
  base emits every non-pure-balance transaction, and the
  ledger records it) — docs/SEAM.md records the move,
  new Messages blob
  `5422cc66874d736efe2ae28ed48f0514d66a21da`.
- The line names the party right: a group destination
  through the dividend's group-name chain (the live
  membership first, the group-profile cache second,
  "Group <first 8 hex>" when neither names it), a
  resident destination through the display-name cache
  ("Resident" while unresolved). The activity asks for
  whichever name is missing — the group profile when the
  group is unnamed, the display-name lookup when the
  resident is — so the line renames itself once the reply
  lands, the friends-list discipline. The open profile /
  membership detail of the peer reads the notice too,
  each no-opping unless its own view is open on that id.
- The silence rules, pinned in the harness: a notice
  naming the grid itself (the zero UUID — an upload, a
  teleport, a tax — keeps the money, so there is no peer
  to name), a zero amount (nothing moved), or a failed
  send (the other viewer names the failure; the balance
  never moved) stays silent, and a self-to-self notice
  still reads as no notice at all.

## What is NOT here

- No Transactions ledger: the base's `TransactionHistory`
  (design §14 U-21) keeps every transaction this session
  observed as a session-local ledger behind a Transactions
  screen — the flat viewer has no history surface at all,
  and Firestorm's money tracker is the in-viewer precedent.
  This step surfaces the latest notice on the flat status
  line only; a ledger view with earned / spent / count is
  a later chunk, and it starts from the same
  MoneyBalanceReply confirmations, not from a new wire.
- No stipend / fee naming: a stipend to us still reads
  through the Received branch, whose source the grid
  names as itself — a zero-UUID source reads "Resident"
  until the branch learns the grid's own name for it.
  The Sent guards (a real destination, a positive amount)
  are what keep the outgoing side true; the inbound side
  carries the same zero-source edge and stays a named
  later chunk, not a silent fix folded into this step.
- No retry, no re-send: the send-once money rule stands —
  this step only reads the grid's answers, it never sends
  a payment.
- The activity's wiring (the Sent branch, the name
  lookups) is covered by the Android compile, not the
  harness — the pay line reads through the activity's
  status-line provider, so no render check can pin it.

## Verification

Host-verified by ProbeHarness section 199 (5 checks, harness
2724 total): the Sent classification for a resident gift
sent elsewhere and for an object sale sent elsewhere; the
group-flagged Sent for a group gift sent elsewhere; the
pending gift still confirming instead of reading Sent, and
a payment elsewhere while one of ours is pending reading
Sent; the silence rules (a zero destination, a zero amount,
a failed send, a self-payment); the Sent line for a
resident, for a group, for an unresolved resident, and for
an unresolvable group ("Group <first 8 hex>"). The section-102
decode check now pins the two group flags (false on the
plain fixture, true on a flagged one), and the section-103
mismatch check is rewritten for the new rule: a pending
mismatch with a different destination, amount or type now
reads Sent (the money went out from us; the pending gift
just isn't confirmed), while a plain balance answer, a
stranger's money, and a self-to-self notice still read
Other. The activity wiring is covered by the
Android compile.

## Still owed

- First run on a Quest.
- The Transactions ledger (design §14 U-21) — a later
  chunk, named above.
- The zero-source inbound naming (a stipend's "Resident")
  — landed as step 146 (docs/M6-PAY-GRID.md).

## Next

Unlisted — the flat status line now names money leaving
as well as money arriving, whoever sent it; the next
genuinely workable M6 piece is the next run's call.
