# M6, step 49 — pay L$ to a resident from VR (Dec 6, 2026)

Landed Dec 6, 2026 (remote 083b9a2a8f89e92f15c3c345332de948a0c47236). Still
UNVERIFIED-ON-DEVICE: nothing here has run on a Quest.

The step-48 balance ("L$ 1234" on the flat status line) told
the wearer what they have, but VR had no way to spend it: no
payment went out, and no payment notice was ever surfaced —
the step-48 doc named surfacing payment notices ("L$ 50 from
Pyn") as a later chunk. This step closes both gaps: the
profile view gains a PAY button that sends a resident gift,
and the MoneyBalanceReply's TransactionInfo block becomes a
payment line on the flat status line — the confirmation of
our own payment, its failure, or a payment someone sent us.

## What landed

- The pure-Kotlin `VrPay` model
  (`app/linkpoint/quest/xr/VrPay.kt`): `validatePayAmount`
  (the trunk's `PaymentValidator` — the flat viewer's pay
  floater's rule — blank is EmptyAmount, a non-digit / zero
  / negative / decimal / overflowing draft is InvalidAmount,
  an unknown balance is BalanceUnavailable, more than the
  balance is InsufficientBalance, and the peer being
  ourselves is SelfTransferNotAllowed, in the validator's
  own order) + `payRefusal` (the refusal each result reads
  as on the profile view's status line — "ENTER AN AMOUNT",
  "INVALID AMOUNT", "BALANCE UNKNOWN", "NOT ENOUGH L$ —
  HAVE 100", "CANNOT PAY YOURSELF") + `payApplyLine`
  ("PAY L$ 50 TO Pyn" — the apply prompt DONE leaves
  standing) + `PendingPayment` (the one payment in flight
  — destination + amount) + `classifyPayNotice` (what one
  MoneyBalanceReply means as a payment) + `payNoticeLine`
  (the flat status line's text for a classified notice).
  Amount drafts trim to 9 digits as typed
  (`PAY_AMOUNT_MAX_LENGTH`).
- The region connect's `payResident` (`RegionConnect`): a
  reliable MoneyTransferRequest (Low 311) carrying
  TRANS_GIFT (5001) — the base's
  `ViewerSession.payResident`, `transferMoney` with the
  gift type and no flags — with an empty description (no
  memo field in this step). Returns false, sending nothing,
  when not CONNECTED, with no circuit, when the amount is
  not positive, or when the destination is the null id.
  The request is sent exactly once, never retried — the
  base's money-safety contract.
- The profile view's PAY button (`VrProfilePanel.kt`): the
  composer row is two halves now — OFFER TELEPORT left,
  PAY right (the row split when this step landed; the
  offer label still fits at value type). The first PAY tap
  latches the pay arm and opens the VR keyboard on the new
  `PAY_AMOUNT` field (zero rect, opened from the profile
  view, never from a form tap — the RENAME discipline);
  DONE returns with the draft standing and the status
  naming the payment to apply, or the refusal; the second
  PAY tap validates and sends. The button draws lit while
  armed (the inventory buttons' discipline) and its label
  reads "PAY L$ <draft>" while armed. Closing the profile
  (BACK, or the chat panel) disarms it and clears the
  draft; a payment already sent is untouched — its
  confirmation still lands on the flat status line.
- The activity's pay wiring (`QuestVrActivity`): the
  volatile `pendingPayment` (written by the PAY tap, read
  by the onMoneyBalance listener) + the volatile
  `paymentNotice` (the last classified notice) + the
  loop-thread `payArmed` / `payDraft` / `payCursor` +
  `payFromProfile()` (a payment already in flight refuses
  with "PAYMENT IN FLIGHT" — one payment at a time, so
  the confirmation match needs it; a refused draft stays
  armed; a send with nowhere to go says "NOT CONNECTED"
  and stays armed; a sent gift records the pending
  payment and says "PAYING L$ N...") + the extended
  `onMoneyBalance` listener (classifies the reply, clears
  the pending payment on its confirmation or failure,
  writes the notice, and — when the profile is open on
  the peer the notice names — writes the notice onto the
  profile view's status line too) + `payLine()` on the
  flat status line, composed at render time from the live
  display-name cache ("Resident" until resolved, never a
  UUID — a received payment also asks for the payer's
  name, so the line renames itself once the lookup
  answers). A fresh login clears the pending payment, the
  notice, and the arm.

## Wire notes

- The request builder was already in the vendored trunk,
  byte-identical to linkpoint-base's
  (`Messages.moneyTransferRequest` — `agentData(agentId,
  sessionId).uuid(agentId).uuid(destId).u8(flags).s32(amount)
  .u8(0).u8(0).s32(transactionType).str1(description)`,
  reliable) — the trunk hardcodes the flags byte to 0,
  which IS the base's value for a resident gift
  (`TransactionFlags.NONE`), and sanitizes the
  description (a no-op for the empty description this
  step sends), so the shell carries no pay wire of its own
  — no SEAM entry is owed. The default transaction type
  (5008, TRANS_PAY_OBJECT) is pinned by the harness; the
  gift passes 5001 explicitly.
- The confirmation match is type + destination + amount:
  the request carries no transaction id the reply could
  echo (the grid assigns it), and the base's
  `MoneyTransaction` carries the same three fields for
  exactly this. A reply with no TransactionInfo block
  (type 0 — the decode's default, step 48's harness pins
  it) is a plain balance answer, never a payment, even
  with a payment pending: the grid's balance answers
  carry no block, so matching one would confirm a payment
  that never happened.
- Paying ourselves is NOT refused on the wire — the base's
  `transferMoney` allows it (the protocol allows it and
  the grid just moves the money back) — so the connect's
  `payResident` sends it (pinned by the harness) and the
  self-refusal lives in the UI validation only.
- A failed notice (success false on the matched gift)
  reports "PAYMENT FAILED" and the balance is unchanged,
  exactly as the base promises; a notice to someone else,
  or with no pending payment behind it, is not ours — the
  balance still updates (the step-48 record), the notice
  itself is not surfaced. A self-to-self notice reads as
  no notice at all.
- Buying an object reuses this discipline (step 95,
  docs/M6-OBJECT-BUY.md): the purchase confirms on the
  same reply shape, matched on type OBJECT_SALE 5000 +
  source ourselves + destination the pending owner +
  amount the pending price — a gift in flight never
  blocks a buy, and a sale TO us surfaces here as a
  received payment, the seller side needing no new code.

## Still owed

- A memo/description field on the payment landed as step
  107 (docs/M6-PAY-MEMO.md): DONE on the amount chains to
  the memo keyboard, and the second PAY tap sends amount +
  memo.
- Paying an object landed as step 109
  (docs/M6-OBJECT-PAY.md): the inspector's PAY button
  opens a pay view with the grid's quick-pay buttons /
  default price, and the second tap sends the
  MoneyTransferRequest TRANS_PAY_OBJECT 5008. Paying a
  group landed as step 59 (docs/M6-PAY-GROUP.md).
- An object paying us landed as step 110
  (docs/M6-OBJECT-PAYS-US.md): a type-5009 OBJECT_PAYS
  notice to us names the object on the flat status line
  — the inspect cache's name when one stands, "Object
  <first 8 hex>" when none does — instead of reading
  "Resident".
- A group dividend landed as step 111
  (docs/M6-GROUP-DIVIDEND.md): a type-6004 GROUP_DIVIDEND
  notice to us names the group on the flat status line
  — the live membership first, the group-profile cache
  second, "Group <first 8 hex>" when neither names it —
  instead of reading "Resident".
- A manual balance refresh from VR landed as step 106
  (docs/M6-BALANCE-REFRESH.md): the chat view's BALANCE
  button re-asks the balance on demand.
- First run on a Quest.
