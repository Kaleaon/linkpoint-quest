# M6, step 94 — a manual refresh while the profile is open with a record on show (Dec 7, 2026)

Steps 46/85 built the profile and its reopen refresh, step 89
put a REFRESH button on the inspector while it is open, step
90 cleared the loading narration when the reply lands, step
91 timed a request that never lands out, and step 93 gave the
no-record profile RETRY — but a peer's profile with a record
on show had no button at all: an about text or a partner
changed after the first open re-asked only on reopen, so the
wearer had to close the view and tap the thread's PROFILE
button again to see the change. This step is the profile's
manual refresh — REFRESH, full width in the edit band,
exactly while a peer's profile has a record on show.

## What landed

- The rule (`VrProfilePanel.kt`): the pure-Kotlin
  `profileRefreshVisible(entry, isOwn)` — true exactly when
  the profile has a record on show (`entry` non-null) and is
  not the wearer's own (`isOwn` false). Our own profile
  never shows it: the band holds the edit halves there, and
  our own changes ride our own edits, which re-ask already
  (M6 steps 86/87), and reopening (M6 step 85). A profile
  with no record never shows it either — that state is
  RETRY's (M6 step 93). Loading never hides it: the request
  in flight is the refresh already going out, and the button
  dims while it runs. RETRY and REFRESH never show together:
  RETRY needs no record, REFRESH needs one, so the two rules
  are disjoint on the entry alone.
- The button (`VrProfilePanel.kt`): `REFRESH` full width in
  the edit band (`retryButton`, the inspector's REFRESH
  geometry — the same rect RETRY rides, one band rect for the
  two buttons that never draw together — BACK ends at y
  0.8516, the status line sits at y 0.935, so the row at y
  0.8594, h 0.0625, touches neither), teal while idle, dimmed
  while a request is in flight. It draws in place of nothing
  a peer's profile used to show there: the band was empty for
  a peer with a record, so nothing usable is hidden by the
  swap — and it never draws for our own profile, whose edit
  halves keep the band.
- The hit (`VrProfilePanel.kt`): `ProfilePanelHit.Refresh`,
  and `ProfilePanelLayout.hitAt` takes the
  `profileRefreshVisible` rule as `refreshVisible` (default
  false — the loaded states the older checks pin) and checks
  the full-width rect before the edit halves while it shows,
  so a tap in the band refreshes instead of reaching an edit
  button that is not drawn; while it hides, the halves hit as
  before. RETRY is checked first, but the two can never show
  together, so the order between them is only a guard.
- The wiring (`QuestVrActivity.kt`): the RETRY dispatch's
  shape, on the same `refreshProfile` — the step-93
  extraction, the inspector's `refreshObjectInspect` shape —
  with the inspector's in-flight guard (a tap while a
  request is out is inert). A refresh re-sends the same plain
  AvatarPropertiesRequest (Low 169, reliable) the first open
  sends, narrates "REFRESHING..." (a record is on show to
  refresh), resets the step-91 clock, and clears the failure
  through `markLoading`, so a failed refresh retries from the
  same button and is never stuck on the old error; a reply
  landing late still clears the line through step 90. A
  refresh that goes nowhere marks failed again and says "NOT
  CONNECTED", and REFRESH stays up for the next tap. The pay
  / lure / friend arms are untouched by a refresh: a standing
  draft survives it, and the REFRESH dispatch never runs
  while the keyboard is open — a tap cannot fire a payment
  by surprise. An edit arm can never be latched while REFRESH
  shows: the arms need our own profile, and REFRESH needs a
  peer's.

No new wire, no trunk change — the request and the reply are
the ones step 46 already sent, so no SEAM entry is owed. The
layout changes only in the loaded-peer state: the edit band
gains REFRESH full width while a peer's profile has a record
on show, and the edit halves stay for our own profile. The
section-139 render check was tightened, not weakened, for
it: a refresh in flight differs from the loaded panel
exactly in the band (REFRESH dimmed), while a failed refresh
is byte-identical to the loaded panel — the failed flag is
invisible in the pixels once a record stands, so the
tightening is the dim, not the failure.

## What is NOT here

- A manual refresh while our own profile is open with a
  record on show: the edit band holds EDIT ABOUT / EDIT URL
  while the open profile is our own, and there is no other
  free band on the view — the composer row is quarters, the
  status line is the bottom line. Our own profile can only
  change through our own edits, which re-ask already (steps
  86/87), and reopening re-asks too (step 85), so the gap is
  a peer editing their own profile from another viewer while
  we watch ours — a reopen covers it. A refresh button for
  our own profile is a later chunk's layout decision, not a
  squeeze.
- The group mask on the inspector: still unrendered — the
  panel has no free band left for it, unchanged from step 82.
- Buying the object from the inspector: the SALE line names
  the price and the sale type, but no buy wire rides this
  step. Correction to the step-89/93 note: the vendored trunk
  DOES carry an `objectBuy` builder (Low 102, in the vendored
  `Messages.kt`) — what it does not carry is a verification:
  no linkpoint-base source in this workspace has an ObjectBuy
  surface at all, and the base's message-template vectors do
  not cover ObjectBuy, so the builder is unverified
  field-for-field and the buy stays a later chunk with its own
  three-way verification (template, base, Lumiya), unchanged
  from step 89.

## Verification

ProbeHarness section 148 (8 checks, harness 2146 total): the
rule (REFRESH shows exactly while a peer's profile has a
record on show, and in no other combination; RETRY and
REFRESH never show together) and the hit (the whole band
hits REFRESH while it shows, the edit halves hit while it
hides, the two-arg default still hitting the halves) and the
renders (REFRESH is teal at the band's gap pixel, where the
edit halves leave background; REFRESH dims while a request
is in flight; a failed refresh with a record keeps the
record on show and shows REFRESH, not RETRY) and the wire
(a refresh sends the same 48-byte reliable
AvatarPropertiesRequest the first request sent —
field-for-field the same body, so the refresh is the same
request, not a new shape). The Android compile + NDK compile
+ host probes + M2 verify ride `verify.sh`, as usual. First
run on a Quest is still owed.

Landed Dec 7, 2026 (remote `da8b0beec755296df15993faed57a76f6e7ecd24`). Still UNVERIFIED-ON-DEVICE: nothing here has
run on a Quest.
