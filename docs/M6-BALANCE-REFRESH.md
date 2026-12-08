# M6, step 106 — a manual L$ balance refresh from VR (Dec 8, 2026)

Landed Dec 8, 2026 (remote `9d80caa795e027e1aae9153cb80b6ee29c0dbe0f`). Still UNVERIFIED-ON-DEVICE: nothing here has
run on a Quest.

The balance the pay flow validates against is the grid's last
report: the connect asks once per connect (step 48), and a
payment's reply refreshes it (steps 49/95) — but VR had no way
to re-ask it. An unknown balance refused every payment with
"BALANCE UNKNOWN" until the connect's answer landed, and a
stale one could refuse a payment the wearer can afford ("NOT
ENOUGH L$ — HAVE 100" against yesterday's number) with no way
to check the real one first. This step closes the gap — the
step-48 owed item: the chat view gains a BALANCE button that
sends the same MoneyBalanceRequest the connect sends, on
demand.

## What landed

- The chat view's BALANCE button (`VrChatPanel.kt`): the
  bottom row's right-hand gap between DONE and TELEPORT
  (0.6172..0.7188 × 0.7656..0.8516) — the last free slot the
  step-19 doc named was TELEPORT's, and the left-hand gap
  between INVENTORY and DONE stays free. The label ("BALANCE",
  7 characters) draws at line type: 84 px at 512 tall, inside
  the 104 px rect, where it would not fit at value type
  (126 px). It draws dimmed while a refresh is out (the
  in-flight guard's idiom — the group-invite cap POST dims
  its buttons the same way), so a tap then sends nothing and
  the wearer sees it is already asking. The sub-views hide it
  — they are already inside the chat's views — and their
  dispatches answer a hit on its rect with silence, the same
  discipline as INVENTORY / TELEPORT on their views.
- The refresh narration + timeout (`VrBalance.kt`):
  `BALANCE_STATUS_ASKING` ("ASKING BALANCE...") +
  `BALANCE_STATUS_NO_ANSWER` ("NO ANSWER") +
  `BALANCE_REFRESH_TIMEOUT_MS` (30 s — the region connect's
  handshake wait, the family's slow-grid bound, the same bound
  the record timeout uses) +
  `balanceRefreshStatusAfterLanding` (clears exactly the
  asking narration — or the aged-out NO ANSWER, the same
  request's narration when the reply lands late — when a
  request is outstanding and the reply succeeded; a failed
  reply answers nothing, so the narration stands until the
  timeout, and with no request out a reply — the connect's
  own, a payment's, or one the simulator sent unasked — is
  not this refresh's answer) +
  `balanceRefreshStatusAfterTimeout` (the asking narration
  past 30 s reads NO ANSWER, an error — the record timeout's
  rule, step 91).
- The activity's refresh wiring (`QuestVrActivity`): the
  `@Volatile balanceRequestedAtMs` clock beside the balance
  record + `refreshBalanceFromChat()` (one refresh at a time
  — a tap while one is out sends nothing; a send with
  nowhere to go says "NOT CONNECTED" and sets no clock; a
  sent request sets the clock and narrates "ASKING
  BALANCE...") + `onBalanceRefreshTick()` riding the frame
  loop's `onFrameTick` beside the record, typing-resend and
  friend-add ticks + the `onMoneyBalance` listener clearing
  the narration on the UI thread when a successful reply
  lands while a refresh is out (the pay-notice rewrite's
  shape — the clock clears with it, so a later tap can
  re-ask) + the fresh-login clear (the clock goes with the
  balance, so a new account never inherits the old one's
  outstanding refresh). Closing the chat panel does not
  cancel the grid's request: the tick runs whether the view
  is up or not, and the narration stands across close, so a
  refresh out when the wearer closes still resolves instead
  of sticking the clock.

## Wire notes

No new wire, no trunk file changed, so no SEAM entry is owed:
the request is the trunk's already-vendored
`Messages.moneyBalanceRequest` (Low 313, reliable) and the
reply the trunk's `Incoming.MoneyBalance` decode, both
byte-identical to linkpoint-base's — the step-48 wire, sent on
demand instead of once per connect. The request carries no id
the reply could echo, so the refresh is correlated by the
clock, not the wire: any successful MoneyBalanceReply landing
while one is out answers it — the balance is fresh then, and
the flat status line already shows the new number. A reply
landing before the tap never clears the narration: the clock
is 0 until the tap sets it.

## Still owed

- A memo/description field on the payment landed as step
  107 (docs/M6-PAY-MEMO.md): DONE on the amount chains to
  the memo keyboard, and the second PAY tap sends amount +
  memo.
- Paying an object (its pay buttons / default price — the
  trunk already has `requestPayPrice` / `PayPriceReply`;
  the UI is a later chunk). Paying a group landed as step
  59 (docs/M6-PAY-GROUP.md).
- The group mask on the object inspector (no free band left).
- A manual refresh while our own profile is open (the edit
  band is full — the halves — so it stays a layout
  decision).
- First run on a Quest.
