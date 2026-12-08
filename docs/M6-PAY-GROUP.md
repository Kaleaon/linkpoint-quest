# M6, step 59 — pay L$ to a group from VR (Dec 7, 2026)

Remote: 4bba6088d9bb87e22da1da692991dcf4bb7a269b (tree 5cdf829a811a5ebb7332c11ed1166c949bf03488, parent db22a77730ba86420a237633a58f0398e5f3a10b).

Paying a group, from VR at last: the membership detail
(step 55) gains PAY on its composer row, and a tap sends
a group gift — the base's `ViewerSession.payGroup`
(MoneyTransferRequest, Low 311, TRANS_GIFT 5001 with the
DEST_GROUP flag), the resident gift's shape with only the
flags byte different. Still UNVERIFIED-ON-DEVICE: nothing
here has run on a Quest.

## What landed

- The trunk's `moneyTransferRequest`
  (`app/linkpoint/core/net/Messages.kt`) now also carries
  the `flags` byte — `flags: Int = 0`, in the base's
  parameter order (`transactionType, flags, description`),
  ported field-for-field from linkpoint-base's
  `moneyTransferRequest` — so a group gift (DEST_GROUP, 2)
  has a wire at last. The default 0 keeps the resident
  gift byte-identical, and the section-103 call now passes
  its flags explicitly. The android trunk carries no flags
  parameter, so docs/SEAM.md records the divergence, same
  class as the step-16 port. New blob
  `9a89706ba3053a1801196e27758473f3713dfd46`.
- The pure-Kotlin `VrPay` model
  (`app/linkpoint/quest/xr/VrPay.kt`):
  `TRANSACTION_FLAGS_DEST_GROUP = 2` (the base's
  `TransactionFlags.DEST_GROUP` — a group gift differs
  from a resident gift *only* by this bit, the official
  viewer's `give_money` packing
  `pack_transaction_flags(false, is_group)`) +
  `PendingPayment.isGroup` (default false — the match is
  type + destination + amount either way, but the
  confirmation line names a group from the membership
  list, never from the display-name cache, so the notice
  carries it) + `PayNotice.Confirmed` / `Failed` carrying
  `isGroup` from the pending payment + `validatePayAmount`
  gaining `isResident: Boolean = true` (the group shape,
  isResident false: the self check is skipped — a group
  id is never the wearer — and no pay-price rules apply,
  so the same amount / balance rules decide alone).
  `payApplyLine` is reused as-is ("PAY L$ 50 TO Furries
  of the Grid").
- The region connect's `payGroup` (`RegionConnect`): a
  reliable MoneyTransferRequest (Low 311) carrying
  TRANS_GIFT (5001) with the DEST_GROUP flag — the base's
  `ViewerSession.payGroup`, `transferMoney` with the gift
  type and the DEST_GROUP flag. The same guards as
  `payResident` (not CONNECTED, no circuit, non-positive
  amount, null destination — false, sending nothing) and
  the same send-once rule: the confirmation arrives
  asynchronously as a MoneyBalanceReply carrying a
  TransactionInfo block, on the `onMoneyBalance`
  listener (the activity's pending-payment match, which
  carries the group shape).
- The `GROUP_PAY_AMOUNT` keyboard field
  (`LoginFormPixels.kt`): the VR keyboard's field when it
  types the L$ amount to pay a group — a separate field
  from PAY_AMOUNT, same zero-rect discipline, label
  "L$ AMOUNT", so the two drafts never share state: a
  group payment typed after a resident one starts empty,
  not prefilled with the resident's amount.
- The membership detail's PAY button
  (`VrGroupMembershipPanel.kt` + the activity): the
  composer row is quarters now — ACTIVATE / NOTICES / PAY
  / LEAVE (the teleport view's quarters fractions), PAY
  teal in the third quarter, lit while the pay arm is
  live, its label reading "PAY L$ 50" once a draft stands
  (the profile view's label idiom). The activity's
  `payFromGroup` is the profile pay's shape on a group:
  the first PAY tap latches the group-pay arm and opens
  the keyboard on GROUP_PAY_AMOUNT; DONE returns with the
  draft standing and the status naming the payment to
  apply, or the refusal; the second PAY tap validates
  (group shape) and sends through `payGroup`, recording
  the pending payment (destination + amount + isGroup),
  disarming, clearing the draft, and saying "PAYING L$
  N...". No open group sends nothing, silently; a payment
  already in flight refuses with "PAYMENT IN FLIGHT"; a
  refused draft stays armed, so the wearer corrects the
  amount instead of starting over; a send with nowhere to
  go stays armed too. BACK from the detail (or the list)
  disarms the arm and clears the draft, and a fresh login
  clears it too — the leave arm's clears, exactly — while
  closing the chat panel leaves it standing, like the
  leave arm: the membership view reopens with the panel,
  and the arm belongs to the open detail.
- The confirmation's naming (`QuestVrActivity`): the flat
  status line's `payLine` resolves a group gift's
  confirmation from the live membership ("Group chat"
  when the group left the list — the list's own fallback
  discipline), never from the display-name cache, which
  holds residents only; and the onMoneyBalance listener
  also writes the notice onto the membership detail
  (`showPaymentOnMembership`, beside
  `showPaymentOnProfile` — each no-ops unless its own
  view is open on that id, so a group notice never writes
  onto a resident's profile and a resident notice never
  writes onto a group's detail).

## What is NOT here

- Paying an object (its pay buttons / default price —
  the trunk already has `requestPayPrice` /
  `PayPriceReply`; the UI is a later chunk) — the
  M6-PAY.md "Still owed" item that remains.
- A memo/description field on the resident payment (the base's
  `payResident` takes one; this step sends "") — landed as
  step 107 (docs/M6-PAY-MEMO.md). A memo on the group gift
  landed as step 108 (docs/M6-PAY-GROUP-MEMO.md).
- A manual balance refresh from VR (a BALANCE button or
  a refresh gesture) — `requestMoneyBalance()` is public
  and ready for it (step 48's owed item, still open).
- Paying a group the wearer is not a member of: the
  membership detail is the only entry point, so only a
  group on the wearer's list can be paid — a gift to an
  outside group has no UI, by design, not by omission.
- First run on a Quest.

## Verification

ProbeHarness section 113 (12 checks, harness 1789
total): the DEST_GROUP bit (2, the base's value); the
flags byte written (2 for a group gift, 0 by default);
the group-shaped validation (a whole amount within the
balance accepted, the self check never firing for a
group, a blank draft and more than the balance still
refused); `payGroup` sending a reliable Low 311 with
flags 2 and returning true, false before connect, and
sending nothing for a zero amount or a null destination;
the group pending confirming and failing with isGroup
carried; the flat line naming the group ("PAID L$ 50 TO
Furries of the Grid"); the detail hit test mapping
ACTIVATE / NOTICES / PAY / LEAVE on their quarters with
BACK first and the gaps null; the detail render drawing
PAY teal in the third quarter, lit while armed with the
draft; GROUP_PAY_AMOUNT with no form rect and its label
reading "L$ AMOUNT". The section-103 call now passes its
flags explicitly (the builder gained the parameter), and
its checks still pin the resident gift byte-identical.
Still owed: first run on a Quest.
