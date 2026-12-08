# M6, step 110 — an object paying us, named (Dec 8, 2026)

Landed Dec 8, 2026 (remote `a83bc38ab290542e8084a71d3b7779507162f6f3`). Still UNVERIFIED-ON-DEVICE: nothing here has run on a Quest.

Step 109 taught the inspector to pay an object, but the
other direction stayed unnamed: when an object pays the
wearer — a tip jar paying back, a vendor's refund, a
street performer's hat tipping the wearer — the grid
answers with a MoneyBalanceReply of type OBJECT_PAYS
(5009), whose source is the object's id. The old
Received branch resolved every source through the
display-name cache, which holds residents only, so the
payment read "L$ 50 FROM Resident" — a name the wearer
could not act on and a payer they could not find. This
step closes the gap: the notice is tagged as an object
payment at classification, and the flat line names the
object — from the inspect cache when a name stands,
"Object <first 8 hex>" when none does — asking the grid
for the object's properties when no cached name stands,
so the line renames itself once the reply lands.

## What landed

- The type, verified before it was ridden: OBJECT_PAYS
  (5009) is the base's `MoneyTransactionType.OBJECT_PAYS`
  (`core/money/Money.kt`, line 43), the official viewer's
  `lltransactiontypes.h` value — the enum exists, the
  base says, "so a MoneyTransaction reported by the grid
  can be named". No other base source carries an
  object-pay confirmation, and no trunk file carries the
  type: the trunk's `PaymentValidator` holds only the
  two types a viewer *sends* (GIFT 5001, PAY_OBJECT
  5008). The constant therefore lives in the shell's
  `VrPay.kt` as `TRANSACTION_TYPE_OBJECT_PAYS`, beside
  `TRANSACTION_FLAGS_DEST_GROUP` — the shell's own
  receive-side constant, never a trunk change, so no
  SEAM entry is owed.
- The classification (`VrPay.kt`): `PayNotice.Received`
  gains `isObject: Boolean = false`, set exactly when
  the reply's type is 5009. The pending-gift match is
  unchanged (type TRANS_GIFT only), so a 5009 notice
  never confirms a gift, and the success / destination /
  source guards are unchanged: a failed 5009, a
  self-sourced one, or one bound for someone else is
  still `PayNotice.Other`. Every other received type
  keeps the resident rule — a sale TO us (type 5000, the
  buyer a resident) still reads as a received payment
  from that resident, and a type-5008 notice to us still
  reads as one too.
- The line (`payNoticeLine`): a received payment from an
  object renders through a second resolver, `objectName`,
  defaulting to `objectPaySourceName` — "Object <first 8
  hex>", the mute list's fallback discipline
  (docs/M6-MUTE-LIST.md), never a UUID. A resident
  received payment still renders through `displayName`,
  and Confirmed / Failed are untouched. The two existing
  `payNoticeLine` call sites that can never see an object
  notice (`showPaymentOnProfile`, `showPaymentOnMembership`
  — their guards return early for any id that is not the
  open resident / group) keep the single-resolver call
  and take the default; only `payLine()` passes the
  inspect-cache resolver.
- The flat line (`QuestVrActivity.payLine`): the object
  resolver reads the live inspect cache — the entry's
  name when one stands (a blank name is no name, the
  inspector's own rule: a blank reads as "-"), the
  "Object <hex>" fallback when none does. The line is
  composed at render time from the live cache, so a name
  landing after the notice renames the line at once —
  the friends-list discipline, for objects.
- The name ask (the `onMoneyBalance` Received branch):
  when the notice is an object payment and no cached
  entry stands (and none is already in flight), the
  activity asks the grid for the object's properties —
  the inspector's own `requestObjectProperties` (Medium
  5, flags 0), marking the cache loading first and
  failed when the request goes nowhere, the refresh's
  idiom. The reply merges into the same cache through
  the existing `onObjectPropertiesFamily` listener, so
  the pay line renames itself with no new listener. The
  step-91 timeout clock is deliberately NOT set: this
  ask is background name resolution, not a view the
  wearer is watching — a later inspector open re-asks
  through `refreshObjectInspect`, which sets the clock
  then. No display-name lookup fires for an object id:
  the resident branch is now guarded by `!notice.isObject`.

## What is NOT here

- Other inbound types still read through the resident
  rule: a group dividend (type 6004) names its group id
  "Resident" — the same class of gap, for a later chunk;
  this step tags only 5009.
- No object-pay history view: the confirmation stands
  on the flat status line until the next notice, the pay
  line's discipline — no ledger of past payments is kept.
- The -2 preset discrepancy from step 109 is untouched:
  the grid's actual bytes for an unset price are still
  unverified; a live-grid check settles it.
- The group mask on the inspector stays unrendered — no
  free band left — and a manual refresh while our own
  profile is open stays a later chunk's layout decision.

## Verification

ProbeHarness section 164 (8 checks, harness 2340 total):
the 5009 constant, the classification tagging a 5009
notice to us as `Received(isObject = true)`, a 5009
notice never confirming a pending gift, a failed /
self-sourced / stranger-bound 5009 ignored, a 5008
notice to us staying a resident payment, the
"Object <first 8 hex>" fallback, the line naming an
object payment from the object resolver and a resident
one from the display names, and the default resolver
reading the fallback. The Android compile + NDK compile
+ host probes + M2 verify ride `verify.sh`, as usual —
"M2 verify OK", full log
docs/verify-2026-12-08-m6-object-pays-us.log. First run
on a Quest still owed.
