# M6, step 48 — the wearer's L$ balance (Dec 6, 2026)

Landed Dec 6, 2026 (remote 4ade93b2e35c61e8c6e7bcf28aca837221a4e027). Still
UNVERIFIED-ON-DEVICE: nothing here has run on a Quest.

The flat viewer shows the wearer's L$ balance in its status
bar — "L$ 1234", "L$ —" while unknown — and asks for it once
per connect (the base's `ViewerSession` sends
MoneyBalanceRequest at connect, and `refreshBalance()` for a
manual refresh). VR had no way to see the balance at all: no
request went out, no reply was read, and the status line
never named it. This step closes the gap: the request goes
out with the connect, the reply lands in a balance record,
and the status line reads it.

## What landed

- The pure-Kotlin `VrBalance` model
  (`app/linkpoint/quest/xr/VrBalance.kt`): one nullable
  integer — null until the first successful MoneyBalanceReply
  lands. `withReply` records the reply's balance only when
  the reply says it succeeded: a failed reply leaves the
  record untouched, so an unknown balance stays unknown and
  a known balance stays known, never wiped by a refusal.
  Zero is a balance, not an unknown ("L$ 0").
  `balanceText()` reads "L$ 1234" when known, "L$ —" while
  unknown — the flat viewer's exact strings, so the wearer
  reads the same balance in VR as on the flat viewer.
- The region connect's `onMoneyBalance` listener +
  `requestMoneyBalance` (`RegionConnect`): the connect
  delivers every MoneyBalanceReply to the listener (the
  trunk's `Incoming.MoneyBalance` decode — Low 314), and
  `requestMoneyBalance` sends a reliable MoneyBalanceRequest
  (Low 313) carrying our agent + session ids and the zero
  UUID — the trunk's `Messages.moneyBalanceRequest` — and
  returns false, sending nothing, when not CONNECTED or with
  no circuit. The connect itself calls it once per connect,
  right after the mute-seed request (the flat viewer's rule:
  the base's ViewerSession asks at connect), so a re-enter
  re-requests the balance from the new sim. The public method
  is the manual refresh — the base's `refreshBalance()`.
- The activity's balance record (`QuestVrActivity`): a
  `@Volatile var balance: VrBalance` (the profiles
  discipline — the region scope writes it, the loop thread
  reads it for the status line, one volatile write swaps the
  whole record), fed by the `onMoneyBalance` listener, which
  re-renders the status line the same frame the reply lands.
  `balanceLine()` reads " — L$ 1234" / " — L$ —" and rides
  the loop line after the presence line. A fresh login clears
  the record, so a new account never reads the old one's
  balance — the connect re-requests it and the line reads
  "L$ —" until the answer lands.

## Wire notes

- Both the request builder and the reply decode were already
  in the vendored trunk, byte-identical to linkpoint-base's
  (`Messages.moneyBalanceRequest` — `agentData(agentId,
  sessionId).uuid(NULL_UUID)`, reliable — and the
  `Incoming.MoneyBalance` decode), so the shell carries no
  balance wire of its own — no SEAM entry is owed.
- The trunk's decode is the newer shape: it keeps the full
  TransactionInfo block (transaction type, source + destination
  ids, amount, item description) where the flat Android
  trunk's older decode drops it — the base's `Money.kt` names
  the shape. A MoneyBalanceReply carrying that block is a
  payment notice as well as a balance answer; its balance
  field IS the new balance, so the notice updates the number
  exactly like a plain answer. The notice itself (who paid
  whom how much) is not surfaced: that is a later chunk, and
  this model never invents it from the fields.
- The reply the grid sends unasked is still delivered to the
  listener — the simulator sends a MoneyBalanceReply whenever
  money moves, not only in answer to the request — so the
  balance follows payments without a refresh.

## Still owed

- Surfacing payment notices on the status line — CLOSED
  in two halves: the received half ("L$ 50 from Pyn")
  landed as step 49's pay line (docs/M6-PAY.md), and
  the outgoing half (a payment we sent elsewhere — "PAID
  L$ 50 TO Pyn") landed as step 145
  (docs/M6-PAY-SENT.md). The fields were already in the
  decoded reply; the display is what each step added.
- A manual refresh from VR landed as step 106
  (docs/M6-BALANCE-REFRESH.md): the chat view's BALANCE
  button re-asks the balance on demand.
- First run on a Quest.
