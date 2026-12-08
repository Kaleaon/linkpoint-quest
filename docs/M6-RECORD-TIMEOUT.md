# M6, step 91 — time out a record request that never lands (Dec 7, 2026)

Steps 46/85 built the profile and its reopen refresh, steps
81/84/89 the inspector and its reopen + manual refresh, and step
90 cleared the loading narration when the reply lands — but a
reply that never comes left the line claiming the record was
still coming: a first request read "LOADING..." and a re-ask
"REFRESHING..." until the view closed or reopened, with no
reply to clear it. This step closes the gap: the frame loop
ticks the pending requests once per iteration, and past the
window the line names the miss — "NO ANSWER", an error — and
the entry is marked failed, so the panel's body reads COULD NOT
LOAD beside it and a reopen retries, the "NOT CONNECTED"
failure idiom.

## What landed

- The rule (`VrRecordStatus.kt`): the pure-Kotlin
  `recordStatusAfterTimeout` — when the line still reads a
  loading narration (`RECORD_STATUS_LOADING` /
  `RECORD_STATUS_REFRESHING`) and the request went out at
  least `RECORD_REQUEST_TIMEOUT_MS` (30 s — the region
  connect's handshake wait is the family's slow-grid bound,
  and a dataserver round trip for one profile or one object's
  properties answers well inside it when the grid is answering
  at all) ago, the line reads `RECORD_STATUS_NO_ANSWER`, an
  error. Anything else stands: a confirmation ("ABOUT SAVED"
  after an about edit), an instruction ("TYPE THE NEW ABOUT"
  while the keyboard is open), an error ("NOT CONNECTED"), or
  a blank line is not the request's narration, and a request
  still inside its window keeps narrating. A request with
  nowhere to go sets no timestamp — its "NOT CONNECTED" never
  times out — and the edit arms' re-ask never sets one either
  (it never narrates), so it can never time out a save
  confirmation. The landing rule (`recordStatusAfterLanding`)
  now clears "NO ANSWER" too: a reply that lands late still
  clears the line, the aged-out narration being the same
  request's narration — the record is on show, so the line must
  not keep claiming no answer.
- The wiring (`QuestVrActivity.kt`): the two new volatiles
  `profileRequestedAtMs` / `inspectRequestedAtMs` (0 when no
  request is outstanding), set at the send sites
  (`openProfile` / `refreshObjectInspect`, only when the send
  went out) and cleared on the matching reply (in the
  listeners' UI-thread posts, beside the step-90 clear),
  on every close (BACK, the chat-panel close, the fresh-login
  clear, the inspector's null-subject close), and when the
  timeout fires. The `onRecordRequestTick` (loop thread) runs
  once per frame iteration through the frame loop's new
  `onFrameTick` hook — the toggle-delivery shape, a handler
  failure counted, never a failed frame — and applies the pure
  rule to each open view, marking the entry failed when it
  fires, the "NOT CONNECTED" idiom: the panel's body reads
  COULD NOT LOAD, and a reopen retries. The tick fires once,
  because after it the status is no longer a loading narration.
- The frame loop (`FrameLoop.kt`): the optional `onFrameTick`
  callback, invoked once per iteration before the capture
  sampling, with the `frameTicksDelivered` /
  `frameTickFailures` / `lastFrameTickFailure` counters, the
  toggle counters' shape. Null when unwired.

No new wire, no trunk change, no layout change — the request
and the reply are the ones steps 46/81 already sent, the panel's
rows stand exactly where they were, so no SEAM entry is owed.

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
- Retrying a timed-out request without closing the view:
  the inspector's REFRESH button already retries from the
  same button (step 89); the profile now has the same button
  — RETRY in the edit band, exactly while the profile has no
  record and has failed — landed as M6 step 93
  (docs/M6-PROFILE-RETRY.md). A failed refresh with a record
  on show still retries on reopen only.

## Verification

ProbeHarness section 145 (9 checks, harness 2119 total): the
rule (LOADING... and REFRESHING... time out at and past the
window, not before it, not with no request outstanding, and
not for another status) and the landing extension ("NO
ANSWER" clears on the open subject's late landing, stands for
another subject) and the renders (a timed-out profile panel
and a timed-out inspector panel each differ from the
refreshing one — the "NO ANSWER" status is visible, not only
a variable). The Android compile + NDK compile + host probes
+ M2 verify ride `verify.sh`, as usual. First run on a Quest
is still owed.

Landed Dec 7, 2026 (remote `d91fe7c7085608a96671009e4f30c460d5462ad7`). Still UNVERIFIED-ON-DEVICE: nothing here has
run on a Quest.
