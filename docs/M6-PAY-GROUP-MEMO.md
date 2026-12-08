# M6, step 108 — a memo on the group payment from VR (Dec 8, 2026)

Landed Dec 8, 2026 (remote `d3619fa50c07cbaaca9cff15c78c79aedd896383`). Still UNVERIFIED-ON-DEVICE: nothing here has
run on a Quest.

The base's `payGroup` takes a description and the trunk's
`moneyTransferRequest` writes it (sanitized, `str1`) — but the
group-pay flow sent "" — a group gift arrived with no word
attached. The flat viewer's pay floater has a memo field; VR
had none for groups. This step closes the gap — the step-107
doc's named later chunk: the membership detail's pay arm
types a memo after the amount, and the second PAY tap sends
amount + memo.

## What landed

- The memo model is shared (`VrPay.kt`): no new model
  function is owed — `payMemoToSend` (a blank draft sends
  "" — no memo — and any other draft sends itself, trimmed
  to 254 chars as typed) and the memoed `payApplyLine`
  ("PAY L$ 50 TO Furries of the Grid - Thanks!", a blank
  memo reading exactly as before) are the resident step's,
  unchanged; the group arm is their second caller. There
  is no default memo: unlike a lure ("Join me") or a
  friend request ("Would you like to be my friend?"), a
  payment has no flat-viewer default text, so an untouched
  memo is an absent one, never an invented one.
- The keyboard field (`LoginFormPixels.kt`): `GROUP_PAY_MEMO`
  (label "MEMO", zero rect, never a form hit — the same
  discipline as PAY_MEMO / LURE_MESSAGE / FRIEND_MESSAGE).
- The arm's new shape (`QuestVrActivity`): DONE on the
  group amount no longer returns to the membership detail
  — when the amount is valid, the keyboard chains to
  GROUP_PAY_MEMO (the DONE tail's chain target is now the
  arm's memo field, not a single PAY_MEMO — the resident
  chain rides the same target), so the wearer types the
  memo right after the amount; DONE on an empty memo sends
  none, and DONE there returns to the membership detail
  with the payment to apply (amount, group, and the memo
  when one was typed — the amount is re-validated there,
  so a payment that stopped being affordable under the
  keyboard reads as refused, never as sendable). A refused
  amount still returns at once, so the wearer corrects the
  amount instead of typing a memo for a payment that cannot
  go. The second PAY tap sends `payGroup(group, amount,
  memo)`; the memo draft clears with the amount draft on
  send, on arming, on BACK from the detail, on closing the
  membership view, on a region change, and on a fresh login
  — a standing memo can never fire later by surprise. The
  PAY button still reads "PAY L$ <draft>" while armed (the
  amount, not the memo — the button is 104 px wide and the
  memo would not fit it).
- The wire is unchanged: the request is the trunk's
  already-vendored `moneyTransferRequest` (Low 311,
  reliable, TRANS_GIFT 5001, DEST_GROUP flag 2) carrying
  the memo as its description — the step-59 wire, with the
  description filled in instead of empty. No trunk file
  changed, so no SEAM entry is owed.

## Wire notes

The confirmation match is unchanged (type + destination +
amount): the MoneyBalanceReply carries no description to
match on, so the memo is never part of the confirmation —
and it is never shown on the confirmation line either
("PAID L$ 50 TO Furries of the Grid", as before). The
grid's reply is the proof; the memo was the wearer's own
word. The send-once rule and the one-payment-at-a-time
rule are unchanged.

## What is NOT here

- Paying an object (its pay buttons / default price —
  the trunk already has `requestPayPrice` /
  `PayPriceReply`; the UI is a later chunk).
- The group mask on the object inspector (no free band
  left — a layout decision, not a squeeze).
- A manual refresh while our own profile is open (the
  edit band is full — the halves — so it stays a layout
  decision).
- First run on a Quest.

## Verification

ProbeHarness section 162 (6 checks, harness 2303 total):
the apply line (with a memo, and blank reading exactly as
before, for a group), the wire (a "Thanks!" description
written as `str1` with flags 2, body 84), the connect
(`payGroup` passing "For the build" through, body 90),
and the field (label "MEMO", zero rect, never a form hit,
out of `formFields`, the keyboard drawing the memo value).
The Android compile + NDK compile + host probes + M2 verify ride `verify.sh`,
as usual. First run on a Quest is still owed.

## Remote sha

Landed Dec 8, 2026 (remote `d3619fa50c07cbaaca9cff15c78c79aedd896383`). Still UNVERIFIED-ON-DEVICE: nothing here has run on a Quest.
