# M6, step 107 — a memo on the resident payment from VR (Dec 8, 2026)

Landed Dec 8, 2026 (remote `134b7c8329bac17a5f778ebb6a69b497de37e856`). Still UNVERIFIED-ON-DEVICE: nothing here has
run on a Quest.

The base's `payResident` takes a description and the trunk's
`moneyTransferRequest` writes it (sanitized, `str1`) — but the
pay flow sent "" — a gift arrived with no word attached. The
flat viewer's pay floater has a memo field; VR had none. This
step closes the gap — the step-106 doc's owed item: the
profile pay arm types a memo after the amount, and the second
PAY tap sends amount + memo.

## What landed

- The memo model (`VrPay.kt`): `PAY_MEMO_MAX_LENGTH` (254 —
  the wire's `str1` cap, the trunk's `MAX_DESCRIPTION_BYTES`)
  + `payMemoToSend` (a blank draft sends "" — no memo — and
  any other draft sends itself, trimmed to 254 chars as
  typed; the trim is the wire's own, so the memo on the
  apply line is the memo the grid gets) + `payApplyLine`
  gaining an optional memo ("PAY L$ 50 TO Pyn - Thanks!",
  a blank memo reading exactly as before — the hyphen is
  the panel font's "-", it has no em-dash, the step-105
  note). There is no default memo: unlike a lure ("Join
  me") or a friend request ("Would you like to be my
  friend?"), a payment has no flat-viewer default text, so
  an untouched memo is an absent one, never an invented
  one.
- The keyboard field (`LoginFormPixels.kt`): `PAY_MEMO`
  (label "MEMO", zero rect, never a form hit — the same
  discipline as LURE_MESSAGE / FRIEND_MESSAGE).
- The arm's new shape (`QuestVrActivity`): DONE on the
  amount no longer returns to the profile view — when the
  amount is valid, the keyboard chains to PAY_MEMO (the
  DONE tail switches the field instead of clearing it),
  so the wearer types the memo right after the amount;
  DONE on an empty memo sends none, and DONE there returns
  to the profile view with the payment to apply (amount,
  peer, and the memo when one was typed — the amount is
  re-validated there, so a payment that stopped being
  affordable under the keyboard reads as refused, never
  as sendable). A refused amount still returns at once,
  so the wearer corrects the amount instead of typing a
  memo for a payment that cannot go. The second PAY tap
  sends `payResident(peer, amount, memo)`; the memo draft
  clears with the amount draft on send, on arming, on
  profile close, on inspector close, and on a fresh login
  — a standing memo can never fire later by surprise. The
  PAY button still reads "PAY L$ <draft>" while armed (the
  amount, not the memo — the button is 104 px wide and the
  memo would not fit it).
- The wire is unchanged: the request is the trunk's
  already-vendored `moneyTransferRequest` (Low 311,
  reliable, TRANS_GIFT 5001, flags 0) carrying the memo
  as its description — the step-49 wire, with the
  description filled in instead of empty. No trunk file
  changed, so no SEAM entry is owed.

## Wire notes

The confirmation match is unchanged (type + destination +
amount): the MoneyBalanceReply carries no description to
match on, so the memo is never part of the confirmation —
and it is never shown on the confirmation line either
("PAID L$ 50 TO Pyn", as before). The grid's reply is the
proof; the memo was the wearer's own word. The send-once
rule and the one-payment-at-a-time rule are unchanged.

## What is NOT here

- A memo on the group gift (step 59's arm still sends
  ""): the same chained keyboard would fit it — the group
  arm's shape is the profile arm's — but the step-106 doc
  named the resident payment, and the group memo is the
  next run's call, not this step's second arm.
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

ProbeHarness section 161 (11 checks, harness 2297 total):
the memo model (blank sends "", a short memo kept, edges
trimmed, a 255-char draft cut to 254, the cap 254), the
apply line (with a memo, and blank reading exactly as
before), the wire (a "Thanks!" description written as
`str1`, body 84; the builder's sanitize trimming "  hi  "
to "hi", body 79), the connect (`payResident` passing
"For the build" through, body 90), and the field (label
"MEMO", zero rect, never a form hit, out of `formFields`,
the keyboard drawing the memo value). The Android compile
+ NDK compile + host probes + M2 verify ride `verify.sh`,
as usual. First run on a Quest is still owed.

## Remote sha

Landed Dec 8, 2026 (remote `134b7c8329bac17a5f778ebb6a69b497de37e856`). Still UNVERIFIED-ON-DEVICE: nothing here has run on a Quest.
