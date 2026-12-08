# M6, step 124 — follow a resident from VR (Dec 8, 2026)

Landed Dec 8, 2026 (remote 96e02e3b6f4a3f11416d7f9dd8da960d7b85db1e). Still UNVERIFIED-ON-DEVICE: nothing here has run on a Quest.

Step 112 named the gap twice over — in
docs/M6-RADAR-OFFER.md and again in
docs/M6-TELEPORT-REQUEST.md: "No follow from a radar row:
the flat dialog's Follow action is a separate surface (an
autopilot state, not a lure) and is still unbuilt in VR."
This step closes it. Follow is an autopilot state, not a
lure: no new wire, no dialog, no IM — the avatar walks
itself toward the resident by steering the AgentUpdate the
frame loop already sends every tick, and stops when the
wearer takes the stick back.

## What landed

- The model (`VrFollow.kt`): `FollowStatus` IDLE /
  FOLLOWING / ARRIVED / LOST; `FollowTarget` (agent id,
  display name, position, `updatedAtMs`); `FollowState` +
  `IDLE`; `FollowControl` (control flags, yaw offset);
  `FollowTick` (+ a `waiting` flag); `startFollow`,
  `followControlFor`, `followTick`, `followLine`,
  `followButtonLabel` / `followButtonLit`; constants
  `FOLLOW_ARRIVE_M = 2f`, `FOLLOW_STALE_MS = 10_000L`,
  `FOLLOW_CONTROL_FLAGS = AT_POS`. Pure Kotlin, no Android
  imports, no new wire — so no SEAM entry is owed.
- The steering: the target bearing (region +X east, +Y
  north — the radar's north-up convention; `yawOf` is yaw
  from +X toward +Y, so bearing = atan2(dy, dx)) becomes a
  yaw offset the posed AgentUpdate carries on top of the
  snap-turn offset, so the avatar's body faces the target
  exactly and AT_POS walks forward. The offset is
  recomputed from the current body yaw every tick, so head
  turns never fight it (head world direction is invariant
  under body-yaw changes, per `PoseAgentUpdate
  .poseRotations` — the same contract as snap-turn).
  Walk only: control flags = AT_POS, no FAST_AT, no
  strafe. Running after a resident is a later tuning chunk.
- The distances are horizontal, like the radar: stop
  within 2 m (`FOLLOW_ARRIVE_M`); a target unseen for 10 s
  is LOST (`FOLLOW_STALE_MS`). ARRIVED is a pause, not an
  end — if the target walks on past 2 m, the follow
  resumes. LOST is terminal until the wearer taps FOLLOW
  again. The target position comes from the presence
  snapshot (32 m) first, the coarse feed (region-wide)
  second — a resident anywhere in the region is followable.
- The button: FOLLOW on the IM thread view, at the
  `inventoryButton` rect (bottom-left, free there since
  the thread view hides INVENTORY), label FOLLOW / STOP,
  lit while following. The radar row was rejected (full:
  OFFER 100 px + REQUEST 130 px; a third button would
  shrink names to ~11 chars), and the profile composer row
  is full too (quarters: OFFER TELEPORT / MUTE / PAY / ADD
  FRIEND). The flow is radar row → thread → FOLLOW,
  mirroring PROFILE. No position known at tap time refuses
  instead of starting a follow that would go lost at once
  ("NO POSITION — <name>"), and following ourselves is
  refused ("CANNOT FOLLOW YOURSELF").
- The frame loop (`QuestVrActivity.kt`): `onFollowTick`
  rides the `onFrameTick` chain after
  `onTypingResendTick`. It reads our position from
  `regionConnect.avatarPosition()`, our yaw from
  `PoseAgentUpdate.bodyYawOf(pose)` + the snap-turn offset
  + `poseCalibration`, and the stick from
  `frameLoop.lastLocomotion.moveMagnitude > 0f`. The
  injection merges into the `locomotionSource` lambda — a
  copy of the intent with OR'd flags + the added yaw
  offset, only while the stick is centred (a deflected
  stick wins outright; the tick also ends the follow on
  stick deflection). Snap-turn does NOT cancel the follow
  (the offset recomputes from the new yaw).
- The rig: rig placement does NOT carry the follow offset
  (the render camera follows the head, not the body — the
  world must never rotate under a still head). The scene's
  `yawOffsetProvider` DOES add it, so the local body mesh
  + attachments + pose proxy turn with the grid-facing
  body yaw (the M4 step 2 AvatarTurn contract).
- The cancels: thumbstick move (the tick), region change
  (`onRegionChanged`), cross-region teleport arrival
  (`onTeleportArrived` — cross-region teleports do NOT fire
  `onRegionChanged`, per step 20), Exit VR teardown, fresh
  login. NOT on panel close (follow is a world activity).
  A same-region TeleportLocal does not cancel.
- The status: `followLine()` on the flat status line after
  `requestLine()` (" — Following Pyn", " — Arrived at
  Pyn", " — Follow lost: Pyn", " — Following Pyn
  (waiting)"), and the thread view's `imStatus`
  ("FOLLOWING <name>", "STOPPED FOLLOWING <name>").
- The render (`VrChatPanel.kt`, `VrImPanel.kt`):
  `renderChatPanelPixels` gains `followLabel` /
  `followLit` (defaulted null / false), drawn after the
  MUTE block at the inventoryButton rect, teal idle
  (`BUTTON_FILL`), lit while following
  (`BUTTON_FILL_HOVER`); `ImPanelState` carries the pair
  and the THREAD branch passes it through. The chat view
  never passes a label, so its INVENTORY button is
  untouched.

## What is NOT here

- Running after a resident: closed by M6 step 125
  (docs/M6-FOLLOW-RUN.md) — past 10 m the follow runs
  (FAST_AT), inside it walks.
- Follow from the radar row or the profile: the button
  lives on the thread view only — both other rows are
  full, and the flow (radar row → thread → FOLLOW)
  mirrors PROFILE.
- LOST auto-retry: a lost follow is terminal until the
  wearer taps FOLLOW again.
- The wearer's own nameplate showing the active group:
  weak — our own plate is not drawn.
- The -2 preset discrepancy: live-grid check only.
- M3 Layer 2 / face-driven social cues: still blocked on
  the base gaze→LookAt surface (the base seed diverged
  from linkpoint-base remote main; the sync belongs to
  the base workstream).

## Verification

ProbeHarness section 178 (18 checks, harness 2516 total):
the start stamping the target and reading FOLLOWING; the
tick walking straight ahead, turning onto a target due
north, and turning the short way round when the target is
behind (offset -3.0, never +3.28); arriving within two
metres and standing still, then walking on again when the
target moves past two metres; losing the target at the
ten-second stale boundary and refreshing the stamp on a
position update; the stick ending the follow the moment it
moves; waiting without a solved pose and without a region
position, the follow standing in both; a lost follow
staying lost when the target reappears; the walk-only flags
(AT_POS, no FAST_AT, 2 m, 10 s); the follow line naming
the follow, the arrival, the loss, and the wait; the button
reading STOP lit for its peer and FOLLOW for anyone else;
the thread render drawing FOLLOW teal at the INVENTORY
rect and STOP lit while following (and no button there
without the label); the button's rect inside the panel and
clear of DONE, composer and SEND; and the FOLLOW draw
touching nothing outside its own rect. The Android compile
+ NDK compile + host probes + M2 verify ride `verify.sh`,
as usual — "M2 verify OK", full log (stdout)
docs/verify-2026-12-08-m6-follow.log. First run on a Quest
still owed.

The run also fixed a scheduling flake in the harness
itself, found while verifying this step: two verify runs
failed two different re-enter checks of one family
("connect chained crossing reports each region to the
status listener", then "connect failed re-enter reports
the failure to the status listener"), both passing on the
other run. The cause was the poll shape — `connect()`
sets CONNECTED / FAILED before `reenterLoop` invokes
`onRegionChanged`, so a state-only poll can read the
changes list before the listener ran. The four polls in
the "reports ... to the status listener" checks now wait
for the listener too (`changes.size == 1` / `2`), the
idiom the teleport-arrival check already used
(`arrived.size == 1`). No production code changed; the
twin checks that poll state without reading a listener
were left alone.
