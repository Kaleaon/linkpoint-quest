# M6, step 109 — pay an object from the inspector (Dec 8, 2026)

Landed Dec 8, 2026 (remote `140c50485373846cdf9548ad8d9cc4dc68b6ab6f`). Still UNVERIFIED-ON-DEVICE: nothing here has run on a Quest.

Steps 81–83 built the inspector and step 95 taught it to
buy. But plenty of objects are not for sale — tip jars,
donation boxes, vendors with a pay price, a street
performer's hat. The grid's pay floater has quick-pay
buttons and a custom amount; VR had no way to pay an
object at all — the wearer could read the name and the
owner and then had to leave VR to pay. This step closes
the gap: a PAY button on the inspector itself, opening a
pay view with the grid's quick-pay buttons and a custom
amount, sending the grid's MoneyTransferRequest
TRANS_PAY_OBJECT on the shell's two-tap money-safety
discipline and confirming it the pay flow's way, on the
MoneyBalanceReply.

## What landed

- The pay-price wire, verified before it was ridden
  (`RegionConnect.requestObjectPayPrice`): the trunk
  already vendored `Messages.requestPayPrice` (Low 161,
  reliable) and the `PayPriceReply` decode (Low 162), but
  no base source this run could check carried them — so
  this step verified both field-for-field against the
  official viewer's `llfloaterpay.cpp` before riding
  them: RequestPayPrice carries one ObjectData block,
  ObjectID UUID (16 body bytes); PayPriceReply carries
  ObjectData (ObjectID + DefaultPayPrice S32) plus
  variable ButtonData blocks (count + per-block PayButton
  S32). The decode was re-checked this step against the
  newer Android trunk copy and is byte-identical. No
  trunk file changed, so no SEAM entry is owed.
- The default-price semantics, the official viewer's:
  PAY_PRICE_HIDE (-1) hides the amount entry + pay
  button; PAY_PRICE_DEFAULT (-2) shows them with no
  prefill; a positive price prefills the amount with its
  absolute value — the trunk's `ObjectPayPrice`
  (`allowCustomAmount`, `suggestedCustomAmount`) reads
  the same way.
- The discrepancy, noted honestly: for a button slot the
  viewer shows it only when the value is > 0 and hides it
  when ≤ 0 (including -2); the trunk's
  `visiblePresetButtons` instead resolves a -2 slot to
  DEFAULT_BUTTONS at that index (1/5/10/20). The sim
  most likely sends positive defaults for an unset price,
  in which case both rules agree; the grid's actual bytes
  for an unset price are unverified. The step uses the
  trunk's rule as-is (vendored, pinned).
- The send wire (`RegionConnect.payObject`): a reliable
  moneyTransferRequest, TRANS_PAY_OBJECT 5008, flags 0,
  description = the object's name. Confirmed two ways:
  linkpoint-base's `ViewerSession.payObject` (dest the
  object id, type 5008, description the object name) and
  the official viewer's `give()` (destination the
  object's UUID, tx_type TRANS_PAY_OBJECT, description
  the root object's name). The newer Android trunk's
  `submitConfirmedPayment` sends an empty description
  for objects — a trunk deviation; the base + the
  official viewer win.
- The confirmation match (type 5008 + source ourselves
  + dest the pending object + amount the pending amount)
  is viewer-derived from the base enum + the pay/buy
  match shapes, exactly like step 95's buy confirmation
  (OBJECT_SALE 5000) — no base source in this workspace
  carries an object-pay confirmation.
- The pay view (`VrObjectPayPanel`): title PAY; "TO:
  <name>"; up to 4 preset quarters ("L$ <n>", the
  selected one lit); a CUSTOM full-width row ("CUSTOM:
  L$ <draft>" / "CUSTOM: TYPE AMOUNT"); BACK; SEND full
  width in the band ("PAY L$ <n>" while sendable, dimmed
  "PAY" otherwise); a status line. Two-tap money-safety
  discipline: select a preset (tap again to deselect) or
  type a custom amount, then SEND — unlike the official
  viewer's quick-pay buttons, which pay immediately on
  one tap; the shell's own rule, like the buy and
  profile-pay arms.
- The keyboard: PAY_OBJECT_AMOUNT (label "L$ AMOUNT",
  zero rect, never a form hit). DONE on it validates the
  custom draft — the apply line or a refusal on the
  pay-view status, the draft standing, the selection
  cleared, back on the pay view. No memo chain — the
  description is the fixed object name. The draft
  prefills with `suggestedCustomAmount` when the default
  price is > 0.
- The inspector band: pay + buy → thirds (REFRESH / BUY
  / PAY); pay only → halves (PAY in BUY's rect); buy
  only → as today; neither → REFRESH full width. PAY is
  dimmed while a payment to this object is in flight.
- The refresh re-asks the pay price alongside the
  properties (step 84's manual refresh), so a changed
  price lands on the panel; the pay price is cached per
  object in `VrObjectInspect` (a later reply replaces).
- The activity wiring: `onPayPrice` merges into the
  inspect cache and re-renders status; `payFromInspectObject`
  mirrors `buyFromInspect` / `payFromProfile` (no entry or
  pay price → return; a payment in flight → "PAYMENT IN
  FLIGHT"; validate → refusal stays open; send false →
  "NOT CONNECTED" stays open; send true → record the
  pending, close the pay view, "PAYING L$ <amount>...");
  `onMoneyBalance` classifies buy first, then object-pay,
  then resident/group pay; the confirmation writes to the
  inspector status when that object is open and to the
  flat line. Object pay and resident/group pay do not
  block each other (different types 5008 vs 5001,
  separate pending slots — the buy precedent); a second
  object pay while one is in flight refuses "PAYMENT IN
  FLIGHT". A pay-price reply that never lands simply
  leaves PAY hidden — no timeout invented; the step-91
  clock covers only the properties request. Fresh-login
  and close-inspect clear the pay view, the pending, and
  the notice.

## What is NOT here

- The group mask: still unrendered — the panel has no
  free band left for it, unchanged from step 82. A group
  line is a later chunk's layout decision, not a squeeze.
- Paying an object from anywhere but the inspector: the
  radar, the chat view, and the inventory have no PAY
  button — the inspector is where the wearer meets the
  object (one tap, one object, no ambiguity), the same
  rule step 80 set for ADD FRIEND.
- An object paying us (type 5009): landed as step 110
  (docs/M6-OBJECT-PAYS-US.md) — the Received branch tags
  a 5009 notice as an object payment and the flat line
  names the object from the inspect cache, "Object <first
  8 hex>" when no name stands; a sale TO us still
  surfaces as a received payment (step 95).
- A pay history view: the confirmation stands on the
  flat status line until the next notice, the pay line's
  discipline — no ledger of past payments is kept.
- The -2 preset discrepancy above: the grid's actual
  bytes for an unset price are unverified; if the grid
  ever sends -2 slots, the trunk rule and the viewer rule
  disagree on what shows — a live-grid check, not a code
  change, is what settles it.

## Verification

ProbeHarness section 163 (29 checks, harness 2332 total):
the wire shapes (RequestPayPrice 16 bytes; payObject
5008 / flags 0 / description the object name, 83 body
bytes for "Vendor"; the PayPriceReply decode incl. the
empty and short forms), `objectPayPriceOf`, the preset
resolution via the trunk rules, the visibility, the
validation/refusals incl. custom-hidden and not-payable,
the amount-to-send selection, the apply line, the send
guards, the classification incl. the source check and
the type-0 plain-balance answer, the notice lines,
PAY_OBJECT_AMOUNT (field + keyboard render), the
pay-view layout/render, the inspector thirds layout/render
+ the in-flight dim, and the pay-price cache. The
Android compile + NDK compile + host probes + M2 verify
ride `verify.sh`, as usual — "M2 verify OK", full log
docs/verify-2026-12-08-m6-object-pay.log. First run on a
Quest still owed.

One cosmetic warning from the verify: QuestVrActivity.kt
line 9305, "condition is always 'false'" — the pay-view
guard tests `id == null` on a non-null UUID. Harmless;
cleanup owed, not worth a re-verify on its own.

## Remote sha

Landed Dec 8, 2026 (remote `140c50485373846cdf9548ad8d9cc4dc68b6ab6f`). Still UNVERIFIED-ON-DEVICE: nothing here has run on a Quest.
