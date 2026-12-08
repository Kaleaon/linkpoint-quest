# M6, step 93 — retry a timed-out profile without closing the view (Dec 7, 2026)

Steps 46/85 built the profile and its reopen refresh, step 90
cleared the loading narration when the reply lands, and step
91 timed a request that never lands out — but the profile had
no manual refresh, so a timed-out profile re-asked only on
reopen: the wearer had to close the view and tap the thread's
PROFILE button again to try once more. The inspector already
had the answer (step 89): a REFRESH button in the free band
between BACK and the status line, re-sending the same plain
request the first open sends. This step is the profile's half
of that button — RETRY, full width in the edit band, exactly
while the profile has no record and has failed.

## What landed

- The rule (`VrProfilePanel.kt`): the pure-Kotlin
  `profileRetryVisible(entry, failed)` — true exactly when
  the profile has no record on show (`entry` null) and its
  last request failed — the COULD NOT LOAD state, timed out
  (M6 step 91) or refused at the send ("NOT CONNECTED"). A
  cached record never shows it: a failed refresh keeps the
  record on show, and its retry still rides reopening. Loading
  never shows it either — the request in flight is the retry
  already going out.
- The button (`VrProfilePanel.kt`): `RETRY` full width in the
  edit band (`retryButton`, the inspector's REFRESH geometry
  — BACK ends at y 0.8516, the status line sits at y 0.935,
  so the row at y 0.8594, h 0.0625, touches neither), teal
  while idle, dimmed while a request is in flight. It draws
  in place of the edit halves: the two never share the band,
  because the halves need a record to edit and RETRY shows
  only while there is none — the edit arms already refuse a
  missing entry with "NO PROFILE LOADED", so nothing usable
  is hidden by the swap. A peer's profile shows it the same
  way our own does.
- The hit (`VrProfilePanel.kt`): `ProfilePanelHit.Retry`, and
  `ProfilePanelLayout.hitAt` takes the `profileRetryVisible`
  rule as `retryVisible` (default false — the loaded states
  the older checks pin) and checks the full-width rect before
  the edit halves while it shows, so a tap in the band
  retries instead of reaching an edit button that is not
  drawn; while it hides, the halves hit as before.
- The wiring (`QuestVrActivity.kt`): `openProfile`'s request
  body is extracted into `refreshProfile` — the inspector's
  `refreshObjectInspect` shape — and the RETRY dispatch rides
  it with the inspector's in-flight guard (a tap while a
  request is out is inert). A retry re-sends the same plain
  AvatarPropertiesRequest (Low 169, reliable) the first open
  sends, narrates "LOADING..." (a first request — there is no
  record on show to refresh), resets the step-91 clock, and
  clears the failure through `markLoading`, so a retry is
  never stuck on the old error; a reply landing late still
  clears the line through step 90. A retry that goes nowhere
  marks failed again and says "NOT CONNECTED", and RETRY
  stays up for the next tap. The pay / lure / friend arms
  are untouched by a retry: a standing draft survives it,
  and the RETRY dispatch never runs while the keyboard is
  open — a tap cannot fire a payment by surprise. An edit
  arm can never be latched while RETRY shows: the arms need
  a cached entry to latch, and the timeout cannot fire while
  one stands (the edit's re-ask never narrates and never sets
  a timestamp).

No new wire, no trunk change — the request and the reply are
the ones step 46 already sent, so no SEAM entry is owed. The
layout changes only in the failed state: the edit band gains
RETRY full width while the profile has no record and has
failed, and the edit halves return once a record stands.

## What is NOT here

- A manual refresh while the profile is open with a record
  on show: landed as M6 step 94
  (docs/M6-PROFILE-MANUAL-REFRESH.md) — REFRESH full width
  in the edit band, exactly while a peer's profile has a
  record on show; our own profile keeps the edit halves
  there, its refresh riding reopening and its own edits.
- The group mask on the inspector: still unrendered — the
  panel has no free band left for it, unchanged from step 82.
- Buying the object from the inspector: the SALE line names
  the price and the sale type, but no buy wire rides this
  step. Correction (M6 step 94): the vendored trunk DOES
  carry an `objectBuy` builder (Low 102, in the vendored
  `Messages.kt`) — what it does not carry is a verification:
  no linkpoint-base source in this workspace has an ObjectBuy
  surface, and the base's message-template vectors do not
  cover ObjectBuy, so the builder is unverified
  field-for-field and the buy stays a later chunk with its own
  three-way verification (template, base, Lumiya).

## Verification

ProbeHarness section 147 (8 checks, harness 2138 total): the
rule (RETRY shows exactly when no record stands and the
request failed, and in no other combination) and the hit
(the whole band hits RETRY while it shows, the edit halves
hit while it hides, the two-arg default still hitting the
halves) and the renders (a failed profile with no record
differs from loading and from a failed refresh with a record
on show; RETRY is teal at the band's gap pixel, where the
edit halves leave background; a failed own profile shows
RETRY, not the edit halves — byte-identical to a failed
peer's; RETRY dims while a request is in flight) and the
wire (a retry sends the same 48-byte reliable
AvatarPropertiesRequest the first request sent —
field-for-field the same body, so the retry is the same
request, not a new shape). The Android compile + NDK compile
+ host probes + M2 verify ride `verify.sh`, as usual. First
run on a Quest is still owed.

Landed Dec 7, 2026 (remote `6d353a7740f6c21f27b1d402f10195f1d9604395`). Still UNVERIFIED-ON-DEVICE: nothing here has
run on a Quest.
