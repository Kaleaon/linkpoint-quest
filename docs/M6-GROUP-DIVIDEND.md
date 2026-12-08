# M6, step 111 — a group dividend, named (Dec 8, 2026)

Landed Dec 8, 2026 (remote `c62529bcd07450c430a1adafff88be66c9959361`). Still UNVERIFIED-ON-DEVICE: nothing here has run on a Quest.

Step 110 named an object paying us, but the same class of gap
stood for groups: when a group pays the wearer a dividend — a
share of the group's income — the grid answers with a
MoneyBalanceReply of type GROUP_DIVIDEND (6004), whose source
is the group's id. The old Received branch resolved every
source through the display-name cache, which holds residents
only, so the dividend read "L$ 50 FROM Resident" — a name the
wearer could not act on and a payer they could not find. This
step closes the gap: the notice is tagged as a group dividend
at classification, and the flat line names the group — from
the live membership when it stands, the group-profile cache
second, "Group <first 8 hex>" when neither does — asking the
dataserver for the group's profile when no name stands
anywhere, so the line renames itself once the reply lands.

## What landed

- The type, verified before it was ridden: GROUP_DIVIDEND
  (6004) is the base's `MoneyTransactionType.GROUP_DIVIDEND`
  (`core/money/Money.kt`, line 47), the official viewer's
  `lltransactiontypes.h` value. No other base source carries
  a dividend confirmation, and no trunk file carries the
  type: the trunk's `PaymentValidator` holds only the two
  types a viewer *sends* (GIFT 5001, PAY_OBJECT 5008). The
  constant therefore lives in the shell's `VrPay.kt` as
  `TRANSACTION_TYPE_GROUP_DIVIDEND`, beside
  `TRANSACTION_TYPE_OBJECT_PAYS` — the shell's own
  receive-side constant, never a trunk change, so no SEAM
  entry is owed.
- The classification (`VrPay.kt`): `PayNotice.Received`
  gains `isGroupDividend: Boolean = false`, set exactly
  when the reply's type is 6004. The pending-gift match is
  unchanged (type TRANS_GIFT only), so a 6004 notice never
  confirms a gift, and the success / destination / source
  guards are unchanged: a failed 6004, a self-sourced one,
  or one bound for someone else is still `PayNotice.Other`.
  Every other received type keeps its rule — a type-5009
  notice to us still tags as an object payment, a sale TO
  us (type 5000, the buyer a resident) still reads as a
  received payment from that resident, and a type-5008
  notice to us still reads as one too. The two flags never
  stand together: one reply carries one type.
- The line (`payNoticeLine`): a received group dividend
  renders through a third resolver, `groupName`, defaulting
  to `groupDividendSourceName` — "Group <first 8 hex>", the
  object fallback's discipline
  (`objectPaySourceName`, docs/M6-OBJECT-PAYS-US.md), never
  a UUID. A resident received payment still renders through
  `displayName`, an object one through `objectName`, and
  Confirmed / Failed are untouched. The call sites pass
  their lambdas positionally inside the parens (the
  step-110 trailing-lambda lesson: a lambda written after
  the call would bind to the new last parameter, leaving
  `displayName` unset) — `showPaymentOnProfile` keeps the
  single-resolver call and takes both defaults, since a
  dividend's group id can never be the open resident peer.
- The flat line (`QuestVrActivity.payLine`): the group
  resolver is the activity's `groupDividendName` — the live
  membership first, the group-profile cache second, the
  "Group <hex>" fallback when neither names it. The
  membership is the direct source: a dividend comes from a
  group the wearer belongs to, and the list lands at login
  (AgentGroupDataUpdate, step 55); the profile cache covers
  a group the list somehow lacks. The membership's own
  fallback ("Group chat" for a blank name) stands when the
  group is listed — the list's discipline, the step-59
  confirmation's. The line is composed at render time from
  the live caches, so a name landing after the notice
  renames the line at once — the friends-list discipline,
  for groups.
- The name ask (the `onMoneyBalance` Received branch):
  when the notice is a group dividend and neither the
  membership nor the profile cache names the group, the
  activity asks the dataserver for the group's profile —
  the step-52 `requestGroupProfileFor`, which dedups one
  request per group per login and un-marks a request that
  goes nowhere, so a later dividend re-asks. The reply
  merges into the same cache through the existing
  `onGroupProfile` listener, so the pay line renames itself
  with no new listener. The send rides the circuit's
  thread-safe `send` (the `requestGroupProfileFor`
  contract), and the neighbouring object arm asks the same
  way from this UI-thread context. The step-91 timeout
  clock is deliberately NOT set: this ask is background
  name resolution, not a view the wearer is watching. No
  display-name lookup fires for a group id: the resident
  branch is now guarded by `!notice.isObject &&
  !notice.isGroupDividend`.
- The membership detail (`showPaymentOnMembership`): a
  dividend landing while its group's detail is open names
  the group through the same `groupDividendName` chain the
  flat line reads, passed as the named `groupName`
  argument — so the detail reads "L$ 50 FROM Builders
  Guild", never "L$ 50 FROM Resident".

## What is NOT here

- Other inbound types still read through the resident
  rule: no other group-carrying type is known — GROUP_LAND_DEED
  (6001), GROUP_OBJECT_DEED (6002), GROUP_LIABILITY (6003)
  and GROUP_MEMBERSHIP_DUES (6005) are the base's neighbouring
  group types, but none of them is a payment *to* the wearer
  the grid is known to send, so none is tagged here; a later
  chunk tags one only on evidence it arrives.
- No pay history view: the dividend stands on the flat
  status line until the next notice, the pay line's
  discipline — no ledger of past payments is kept.
- The group mask on the inspector stays unrendered — no
  free band left — and a manual refresh while our own
  profile is open stays a later chunk's layout decision.

## Verification

ProbeHarness section 165 (8 checks, harness 2348 total):
the 6004 constant, the classification tagging a 6004
notice to us as `Received(isGroupDividend = true)`, a 6004
notice never confirming a pending gift, a failed /
self-sourced / stranger-bound 6004 ignored, a 5009 notice
to us still tagging as an object payment and a resident
gift staying untagged, the "Group <first 8 hex>"
fallback, the line naming a dividend from the group
resolver (and a resident one from the display names, an
object one from the object resolver, a confirmation from
the display names), and the default resolver reading the
fallback. The Android compile + NDK compile + host probes
+ M2 verify ride `verify.sh`, as usual — "M2 verify OK",
full log (stdout) docs/verify-2026-12-08-m6-group-dividend.log
— the compile warnings and loader noise rode stderr, and
the /tmp copy of the combined result was gone before the
merge, so the log carries the stdout stream only (the
step-106 lesson, this time on the stderr half).
First run on a Quest still owed.
