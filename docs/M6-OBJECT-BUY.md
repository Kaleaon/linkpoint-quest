# M6, step 95 — buy the object from the inspector (Dec 7, 2026)

Steps 81–83 built the inspector and taught it the sale:
the SALE line names the price and the sale type, but VR had
no way to buy the object — the wearer could read "SALE:
L$ 250 (COPY)" and then had to leave VR, or leave the
object, to pay for it anywhere else. This step closes the
gap: a BUY button on the inspector itself, sending the
grid's ObjectBuy on a two-tap arm and confirming it the
pay flow's way, on the MoneyBalanceReply.

## What landed

- The buy wire, verified before it was ridden
  (`RegionConnect.buyObject`): the trunk already vendored
  `Messages.objectBuy` (Low 102, reliable), but no
  base source this run could check carried it — so this
  step verified the builder field-for-field against
  Lumiya's `ObjectBuy.java` PackPayload before riding it:
  header short -1, byte 0, byte 102; AgentData AgentID /
  SessionID / GroupID / CategoryID in that order; one
  ObjectData block (count byte 1, ObjectLocalID U32,
  SaleType U8, SalePrice S32); 74 body bytes (Lumiya's
  CalcPayloadSize 78 is 74 + 4 header bytes). Lumiya's
  `SLAgentCircuit.BuyObject(localId, saleType, salePrice)`
  fills GroupID from the active group (or the zero UUID)
  and CategoryID from the inventory root folder — this
  step passes the same two ids the activity already
  carries (`activeGroup.activeId`, `inventory.rootId`,
  zero UUID when unset). Lumiya sets zeroCoded=true, but
  the trunk never zero-codes any message (`Circuit.send`
  → `PacketCodec.encode`, which clears ZEROCODE) and the
  simulator accepts un-zero-coded packets — the buy rides
  the same path every other message rides. No trunk file
  changed, so no SEAM entry is owed.
- The BUY button (`VrObjectInspectPanel`): while the grid
  lists the object (saleType in 1..3), the free band
  between BACK and the status line halves — REFRESH on
  the left, BUY on the right, the profile edit-band
  halving idiom (step 87), 24 px between them:
  `PanelRect(0.0469f, 0.8594f, 0.4414f, 0.0625f)` and
  `PanelRect(0.5117f, 0.8594f, 0.4414f, 0.0625f)`. While
  the object is unlisted, REFRESH keeps its full width
  and BUY draws nowhere — the button is the listing's
  shadow, not a permanent control. The label names the
  price — "BUY L$ 250" — and gains a "?" while the arm is
  pending. Teal while idle, lit on hover, lit while the
  arm is pending (the inventory MOVE arm's idiom), dimmed
  while a purchase is in flight.
- The two-tap arm (`VrObjectBuy.ObjectBuyArm`, the
  delete / remove / leave arms' shape): the first tap
  arms it and says "BUY L$ N — TAP AGAIN" on the
  inspector's status line, the second tap confirms at the
  armed price. BACK, REFRESH, closing the view, opening
  another object, and a fresh login disarm it — a
  standing arm can never fire later by surprise. The
  entry cannot change between the two taps (only a
  refresh replaces it, and a REFRESH tap disarms first),
  so the armed price is the listing's price.
- The validation (`validateBuy` / `buyRefusal`): the
  trunk's `PaymentValidator` on the listing's price, so a
  purchase obeys the same money safety as a gift — our
  own object refused ("CANNOT BUY YOUR OWN"), an unknown
  balance refused ("BALANCE UNKNOWN"), a short balance
  refused ("NOT ENOUGH L$ — HAVE n"). A refused purchase
  stays armed, so the wearer re-taps after the balance
  lands instead of starting over. A L$0 listing is free
  and sends with no balance at all — ObjectBuy is not a
  MoneyTransferRequest, so no balance is needed to send
  one.
- The send (`QuestVrActivity.buyFromInspect`): one purchase
  in flight at a time — a second tap while one is pending
  refuses "BUY IN FLIGHT" (the confirmation match needs
  it; a gift in flight does not block a buy — the two
  matches key on different types). The local id resolves
  fresh from the live world snapshot by the object's full
  id at send time — a tap's local id goes stale on a
  region crossing — and a snapshot that no longer carries
  the object refuses "OBJECT GONE", sending nothing. A
  send with nowhere to go says "NOT CONNECTED" and stays
  armed. A sent purchase records the pending buy (object
  + owner + price + name), disarms, and says "BUYING
  L$ N...".
- The confirmation (`classifyBuyNotice`, the pay flow's
  discipline — docs/M6-PAY.md): the MoneyBalanceReply's
  TransactionInfo block, matched on type OBJECT_SALE 5000
  (the base's `MoneyTransactionType.OBJECT_SALE` — no
  base source carries an ObjectBuy confirmation, and this
  doc says so plainly: the match is viewer-derived from
  the base enum and the pay match's shape) + source the
  wearer + destination the pending owner + amount the
  pending price. A match confirms ("BOUGHT <name>") or
  reports the failure ("BUY FAILED"); a mismatch, a gift
  (5001), a plain balance answer (type 0), and a reply
  with no purchase pending are not ours. The listener
  classifies the buy first, then the pay — a gift reply
  while a purchase is pending still surfaces as a
  received payment, and a sale TO us (someone bought our
  object) reads as one too: the seller side needs no new
  code. The confirmation lands on the inspector's status
  line only while that object's inspector is open, and on
  the flat status line as " — BOUGHT <name>" / " — BUY
  FAILED" either way (the pay line's discipline: the line
  stands until the next notice or a fresh login). A type-0
  reply never confirms, the same stuck-pending property
  as pay — no timeout is invented for it.

No new wire shape, no trunk change — the buy rides a
builder the trunk already vendored, verified against
Lumiya this step, and the confirmation rides the reply
the balance already carries, so no SEAM entry is owed.

## What is NOT here

- The group mask: still unrendered — the panel has no free
  band left for it in the log's area (the next row down
  would touch BACK), unchanged from step 82. A group line
  is a later chunk's layout decision, not a squeeze.
- The base mask: landed as step 155 (docs/M6-OBJECT-INSPECT-BASE-PERMS.md) — it reads as BASE PERMS, the ceiling the other masks sit under.
- Buying from anywhere but the inspector: the radar, the
  chat view, and the inventory have no BUY button — the
  inspector is where the wearer meets the listing (one
  tap, one object, no ambiguity), the same rule step 80
  set for ADD FRIEND.
- A purchase history view: the confirmation stands on the
  flat status line until the next notice, the pay line's
  discipline — no ledger of past purchases is kept.
- Paying an object: LANDED as step 109
  (docs/M6-OBJECT-PAY.md) — the MoneyTransferRequest to an
  object, TRANS_PAY_OBJECT 5008, on a PAY button in the
  inspector band with its own pay view (quick-pay presets
  + custom amount, two-tap arm, confirmation the pay
  flow's way). Buying is the ObjectBuy wire, not a payment
  to the object — a different message, a different match.

## Verification

ProbeHarness section 149 (18 checks, harness 2164 total):
the visibility (BUY exactly while saleType is 1..3),
the label (the price, the armed price with "?"), the
validation (our own object, unknown balance, short
balance, within it, a free listing with no balance), the
refusals (each named, null for a valid purchase), the arm
(first tap arms, second confirms at the armed price,
re-target, disarm), the wire (a reliable Low 102, 74 body
bytes, Lumiya's field order, the zero-UUID defaults), the
send (true with the message on the wire, false before
connect, false for a negative price, no message sent),
the classification (confirm, fail, the mismatches, a
gift, a plain balance answer, no pending purchase, a sale
to us), the notice line (the bought name, "OBJECT" for a
blank name, the failure), the layout (BUY the right half,
REFRESH the left, the gap a miss, REFRESH full width
while BUY hides), and the render (BUY teal on the right
half while listed, the gap background while it shows and
REFRESH teal while it hides, lit while pending, dimmed
while in flight). The pre-existing section-143 hover check
was updated, not weakened: the hover point moved from
the band's centre — now the 24 px gap between the halved
REFRESH and BUY — to the left half's centre. The Android
compile + NDK compile + host probes + M2 verify ride
`verify.sh`, as usual. First run on a Quest is still owed.

Landed Dec 7, 2026 (remote `8b7b9b7bc74f6714bb3cc88fd76f6c7e76718058`). Still UNVERIFIED-ON-DEVICE: nothing here has
run on a Quest.
