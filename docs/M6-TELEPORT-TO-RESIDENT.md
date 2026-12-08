# M6, step 139 — teleport to a resident from VR (Dec 8, 2026)

Landed Dec 8, 2026 (remote f6b1b3585de91a2036d2c2148e6e04adb13fe34d). Still
UNVERIFIED-ON-DEVICE: nothing here has run on a Quest.

The flat viewer's RadarTeleportDialog carries four actions —
Teleport, Offer, Request, Follow — and VR had three of
them: Offer landed as step 112, Request as step 123,
Follow as step 124. Teleport was the missing one: the
wearer could invite a resident here, ask to be invited
there, or walk after them, but never just go to them. This
step closes the set: the IM thread view carries a TELEPORT
button, and a tap teleports to that resident's position in
the current region.

## What landed

- The wire: none new. The send is the step-19
  `RegionConnect.teleportTo` — a reliable
  TeleportLocationRequest carrying the region handle + the
  local position — aimed at the resident's feed position
  instead of a typed form. The arrival is the grid's own:
  TeleportLocal lands a same-region teleport,
  TeleportFailed refuses it, and the teleport view's
  history records the landing like any other teleport
  (M6 step 60). No trunk file changed, so no SEAM entry
  is owed.
- The position (`VrTeleportToResident.kt`): the pure-Kotlin
  `teleportToResidentRefusal` + `residentTeleportTarget` +
  the TELEPORTING TO / ARRIVED AT status lines. The
  position is the grid's own — the presence snapshot
  inside 32 m first, the coarse feed region-wide second,
  the follow's two sources, so a resident anywhere in the
  region is teleportable, not only a nearby one. Unlike
  the follow, which steers horizontal only, the teleport
  carries the resident's height too: a resident on a sky
  platform is landed at their height, not dropped to the
  ground under them. The refusals name the miss — self
  first ("CANNOT TELEPORT TO YOURSELF"), then no region
  ("NOT CONNECTED"), then no position ("NO POSITION —
  <name>", the follow's idiom) — and a non-finite position
  reads as no position, never a guessed landing.
- Same-region only: the feeds carry only the current
  region — a resident across the border has no position in
  them, so there is nothing to aim at. That is the same
  bound Firestorm's teleport-to-avatar carries: its `tp2`
  command teleports "to any avatar in the same region",
  and its radar's right-click menu offers teleport to a
  nearby resident. The base carries no teleport-to-avatar
  helper, and the flat viewer's staged RadarTeleportDialog
  patch was not available locally to pin against — the
  authority here is the step-19 wire (the map and the form
  already teleport to a feed position this way) plus the
  Firestorm precedent, and the doc says so plainly.
- The button: TELEPORT on the IM thread view, at the chat
  view's TELEPORT rect (bottom-right, 0.7188..0.9531 ×
  0.7656..0.8515) — the thread view hides the teleport
  view button, so the rect is free. The radar row was
  rejected (full: OFFER 100 px + REQUEST 130 px; a third
  button would shrink names to ~11 chars, the step-124
  reason) and the profile composer row is full too
  (quarters: OFFER TELEPORT / MUTE / PAY / ADD FRIEND).
  The flow is radar row → thread → TELEPORT, mirroring
  PROFILE and FOLLOW. One-shot, never lit: the send
  narrates on the thread's status line instead.
- The send (`teleportToResidentFromThread`): the follow
  toggle's shape — the peer's name from the thread, the
  position from `followTargetPosition`, the handle from
  the region connect, the refusal answering at once on the
  thread's status line, the send recording the pending
  peer + name, "TELEPORTING TO <name>" on success. A
  teleport while following the same peer is fine —
  TeleportLocal does not cancel a follow, and landing
  within 2 m reads ARRIVED on it.
- The arrival pairing: the TeleportLocal / TeleportFailed
  listeners consume the pending peer (the profile reply's
  `runOnUiThread` rule for the status write) — "ARRIVED
  AT <name>" / "TELEPORT FAILED: <reason>" on the thread's
  status line while that thread is still open, silence
  otherwise. A later teleport send clears the pending
  first — form, home, landmark, place, event, each at its
  own send site, only on a successful send (a failed send
  clears nothing: nothing went out, so the pending still
  owns the next arrival) — so an arrival never names the
  wrong resident. A fresh login and Exit VR clear it too,
  so a pending teleport can never report into a new
  session.

## What is NOT here

- Cross-region teleport to a resident: the feeds carry
  only the current region, so a resident across the border
  has no position to aim at. The wearer teleports to the
  neighbouring region by name (the step-19 form) and
  follows or teleports from there.
- A teleport from the radar row or the profile: both rows
  are full, and the flow (radar row → thread → TELEPORT)
  mirrors PROFILE and FOLLOW.
- The wearer's own nameplate showing the active group:
  weak — our own plate is not drawn.
- The -2 preset discrepancy: live-grid check only.
- M3 Layer 2 / face-driven social cues: still blocked on
  the base gaze→LookAt surface (the base seed diverged
  from linkpoint-base remote main; the sync belongs to the
  base workstream).

## Verification

Host-verified by ProbeHarness section 193 (11 checks,
harness 2650 total): the refusals (a real peer passes,
self refuses before position, a missing region refuses
before a missing position, a missing or non-finite
position names the peer); the target (the handle rides
verbatim, the resident's height rides with it, a
non-finite position refuses); the status lines (the
TELEPORTING TO / ARRIVED AT wording, the TELEPORT label);
the hit (TELEPORT at its rect, nothing in the gaps); the
rect (inside the panel, clear of DONE / FOLLOW / composer
/ SEND); and the render (TELEPORT teal at the TELEPORT
rect, no teal there without the label, the draw touching
nothing outside its own rect). The Android compile + NDK
compile + host probes + M2 verify ride `verify.sh`, as
usual — "M2 verify OK". First run on a Quest still owed.
