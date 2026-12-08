# M6, step 90 — the status line clears when the record lands (Dec 7, 2026)

Steps 46/85 built the profile and its reopen refresh, steps
81/84/89 the inspector and its reopen + manual refresh — but
both views narrated a request on their status line and never
took the narration back: a first request read "LOADING...",
a re-ask "REFRESHING...", and the line still read that way
after the reply landed, until the view closed or reopened.
The record was on show and the line still claimed it was
coming. This step closes the gap: the reply landing clears
the loading narration on the open view's status line, so a
blank line beside a record on show is the idle signal — the
way the inspector's REFRESH button going teal again already
is.

## What landed

- The rule (`VrRecordStatus.kt`): the pure-Kotlin
  `recordStatusAfterLanding` — when the reply is for the
  view's open subject and the line still reads a loading
  narration, the narration clears (and the error flag clears
  with it — a loading narration never carries an error).
  Anything else stands: a confirmation ("ABOUT SAVED" after
  an about edit), an instruction ("TYPE THE NEW ABOUT"
  while the keyboard is open), or an error ("NOT
  CONNECTED") is not the request's narration, and a reply
  for another subject clears nothing — the wearer may have
  a refresh out for one resident while reading another's
  cached profile. The two narrations are consts now
  (`RECORD_STATUS_LOADING` / `RECORD_STATUS_REFRESHING`),
  shared by the two request sites (`openProfile` and
  `refreshObjectInspect`) so the rule and the requests can
  never drift apart; the other views' "LOADING..." strings
  (the inventory folder rows, the landmark picker) are
  their own narrations and stay literals.
- The wiring (`QuestVrActivity.kt`): the `onProfile` and
  `onObjectPropertiesFamily` listeners clear the line in
  the UI-thread post they already make before
  `renderStatus()` — the payment notice's idiom (step 49's
  `showPaymentOnProfile` writes the same two vars from the
  same post, guarded by the same open-subject check), so
  no new threading shape rides this step. The guard is
  the view's own: `profileOpen && props.avatarId ==
  profilePeer` for the profile, `inspectOpen &&
  props.objectId == inspectObjectId` for the inspector.
- The save confirmation stands: an about or URL edit says
  "ABOUT SAVED" / "URL SAVED" and re-asks the profile —
  but the edit's re-ask never narrates (it marks loading
  and requests, without touching the status), so the
  landing finds a confirmation, not a loading narration,
  and leaves it. The wearer sees the save until they do
  something else; the new record is the confirmation's
  proof. A failed request draws no reply, so its "NOT
  CONNECTED" stands too — and a refresh that never lands
  still reads "REFRESHING...", the same as before: this
  step clears a narration on landing, it does not time
  one out.

No new wire, no trunk change, no layout change — the
request and the reply are the ones steps 46/81 already
sent, the panel's rows stand exactly where they were, so
no SEAM entry is owed.

## What is NOT here

- The group mask on the inspector: still unrendered — the
  panel has no free band left for it, unchanged from step
  82. A group line is a later chunk's layout decision, not
  a squeeze.
- Buying the object from the inspector: the SALE line
  names the price and the sale type, but no buy wire rides
  this step — `ObjectBuy` is in no vendored trunk or
  linkpoint-base source this run grepped (the Android
  workstream's remote snapshots carry it, unvendored here
  and unverified field-for-field), so the buy stays a later
  chunk with its own three-way verification, unchanged from
  step 89.
- A manual refresh while the profile is open: the refresh
  rides reopening (and the re-ask after a sent about edit),
  not a button — the edit band holds EDIT ABOUT / EDIT URL
  while the open profile is our own. A refresh button is a
  later chunk's layout decision, not a squeeze, unchanged
  from step 87.
- Timing out a request that never lands: a refresh whose
  reply never arrives still reads "REFRESHING..." until
  the view closes or reopens — the landing clear only
  fires on a landing. A timeout landed as step 91
  (docs/M6-RECORD-TIMEOUT.md), not this one.

## Verification

ProbeHarness section 144 (9 checks, harness 2110 total):
the rule (LOADING... and REFRESHING... clear on the open
subject's landing, with the error flag; a reply for
another subject clears nothing, and neither do a save
confirmation, an instruction, an error, or an already
blank line) and the renders (a loaded profile panel and a
loaded inspector panel each change when the narration
clears — the cleared status is visible, not only a
variable). The Android compile + NDK compile + host
probes + M2 verify ride `verify.sh`, as usual. First run
on a Quest is still owed.

Landed Dec 7, 2026 (remote `34c935386e3db3a551e9f259901c9f0df177c268`). Still UNVERIFIED-ON-DEVICE: nothing here has
run on a Quest.
