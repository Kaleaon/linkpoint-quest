# M6 parity, step 31 — sit down / stand up

Landed Dec 6, 2026 — remote: c23da23da4159311cd54952e61d61964518ef2b1 (UNVERIFIED-ON-DEVICE).

## Why this step

M6 step 24 gave the wearer hands on the world — grab, hold,
drag. The other half of being embodied in a world is posture:
sitting down. Without it the wearer can touch a chair but
never sit in it, and the avatar stands through every pose
ball, campfire and meeting. The base already has the verbs
(linkpoint-base ViewerSession.sitOnGround / standUp /
requestSitOnObject, U-55) and the vendored trunk already
carries the wire (`AgentControl.SIT_ON_GROUND` /
`STAND_UP`, `Messages.agentRequestSit` High 6,
`Messages.agentUpdate` with its control-flags slot); this
step is the shell half: the model, the view, and the sends.

## The wire, as the base has it

The shape follows linkpoint-base's `ViewerSession` (base-seed
`sitOnGround` / `standUp` / `requestSitOnObject`) — the base
is the authority here:

- Sitting on the ground is one AgentUpdate carrying
  SIT_ON_GROUND (0x20000). The simulator latches the state
  transition on receipt; the bit rides exactly one AgentUpdate
  (a lost unreliable packet means the sit did not happen — the
  shell retries). Standing is the same shape with STAND_UP
  (0x10000) — the same one-pulse rule.
- Sitting on an object is a reliable AgentRequestSit (High 6)
  carrying the object's full id + a sit offset (zero here —
  the base defaults it the same way). It is sent at once, not
  staged on the idle update.
- The base's sit state comes back from the simulator: the
  AvatarAnimation echo feeds the AO engine, which reads
  sittingOnPrim from the seat root of the self avatar's parent
  chain (a seat that is not the avatar itself means seated on
  a prim). The shell does not listen for that echo yet — so
  the pose this step records is the *requested* one, and the
  doc says so everywhere it matters.

One wire correction found while writing the harness check,
noted not used: `agentData` is only the two ids
(agent + session) — the circuit-code u32 belongs to
CompleteAgentMovement (which appends it), not to agentData.
An AgentRequestSit body is agent id, session id, target id,
then the zero offset — no circuit code anywhere in it. The
first version of the check read a phantom u32 and failed;
the decode in the doc is the corrected one.

## What landed

- New `app/linkpoint/quest/xr/VrSit.kt` (pure Kotlin):
  `SitPose` (STANDING / SITTING_GROUND / SITTING_OBJECT) +
  `VrSitState` (the requested pose, the sitting object's ids
  when seated on one, the last grabbed object's ids as the
  sit-on-object target; the toggle's label — SIT ON GROUND
  while standing, STAND UP while sitting — the state line,
  and the object button's label carrying the target's local
  id; `withTouchedObject` / `afterSitOnGround` /
  `afterStandUp` / `afterSitOnObject` as pure transitions).
- New `app/linkpoint/quest/xr/VrSitPanel.kt` (pure Kotlin):
  `SitPanelState` (the sit state, hover, status);
  `SitPanelLayout` (the one definition the rasterizer draws
  and `itemAt` hit-tests: title at y 20, the state line at y
  64, the toggle at y 144..196, SIT ON OBJECT at y 216..268,
  the touch hint at y 320 while nothing is touched, BACK at
  y 392..436 — the chat DONE's spot — the status line at y
  478); `renderSitPanelPixels` (the pose as a centred state
  line; the toggle teal and always live — a tap while the
  pulse is in flight re-sends it, the base's retry rule;
  SIT ON OBJECT teal with a target, dimmed without one, with
  the "TOUCH AN OBJECT FIRST" hint in its place).
- `RegionConnect`: `sitOnGround()` / `standUp()` (stage the
  one-pulse flag — false, staging nothing, when not CONNECTED
  or with no circuit; the latest request wins while one is
  staged) + `requestSitOnObject(targetId)` (a reliable
  AgentRequestSit at once; false, sending nothing, when not
  CONNECTED) + the `pendingSitFlags` consumption in
  `sendAgentUpdate` (after the circuit null-check, so a flag
  never vanishes unsent; OR'd with the locomotion flags on
  both the posed and the idle paths) + the
  `agentUpdatesWithSitPulse` counter + the `disconnect()`
  clear (a staged pulse never rides the next login's first
  update).
- `VrTeleportPanel.kt`: the teleport view's action row is
  quarters now — TELEPORT / HOME / LANDMARKS / SIT — and SIT
  opens the sit view. The teleport view is the movement hub,
  and the sit view is its sub-view the way the landmark
  picker is; the chat view was already full (TELEPORT was its
  last free slot), so the sit view could not live there.
- `QuestVrActivity`: `sitOpen` (volatile) + `sitState`
  (volatile — the flat status line reads it from the UI
  thread) + the status + the pixel cache; the pixels
  provider's sit branch (before the teleport's, so the view
  shows while it is up); the click dispatch's sit branch
  before the teleport's (the toggle, the object sit, BACK);
  `toggleSit()` / `sitOnTouchedObject()` (send first, record
  the pose only after the send succeeds — a failed send
  never reads as sitting; the object sit refuses with TOUCH
  AN OBJECT FIRST while nothing is touched); `onObjectDrag`
  recording the last grabbed object's full + local ids as
  the sit target (recorded whether or not the grab sent —
  the target is what the wearer touched, and the sit request
  says NOT CONNECTED itself when it has nowhere to go; a
  grab with no full id names nothing); the flat status
  line's `sitLine()` (" — sitting" / " — sitting on object
  1234", blank while standing, so the pose reads with the
  panel hidden); `closeChatPanel` closing the sit view with
  the panel; the fresh-login clear (a fresh login's avatar
  starts standing, the old login's touched object is not the
  new one's target); the Exit VR clear (the view closes, the
  pose stands — exiting VR does not disconnect the region).
- `tools/ProbeHarness.kt` section 85 (11 checks) + the two
  new files in `verify.sh`'s PURE list (the harness compiles
  an explicit file list — a new pure file that is not listed
  there fails the harness compile with unresolved references,
  which is what the first verify run of this step did).

## Verification

- Full run (bare `bash .../verify.sh`, no redirect, no
  decoration): harness 1391/1391, 0 failures (11 new
  section-85 checks); Android compile clean; NDK compile clean
  (real + stub); host probe 5/5 + 4/4, session 23/23 + 25/25,
  swapchain 17/17 + 18/18, copy 22/22 + 23/23, frame 19/19 +
  20/20, sample 19/19 + 20/20, filament 13/13 + 19/19, quad
  36/36 + 37/37, face 18/18 + 19/19. (Verified Dec 6, 2026 —
  verify run 3, exit 0, "M2 verify OK"; run 1 failed at the
  harness compile — the new files were not in verify.sh's
  PURE list; run 2 failed one check — the AgentRequestSit
  decode read a phantom circuit-code u32 that agentData does
  not carry, see above.)

## Step 32 — the AvatarAnimation echo (Dec 6, 2026)

Landed Dec 6, 2026 — remote: d4ca71f433b9d2de6a27aa300a81c953d3813e10 (UNVERIFIED-ON-DEVICE).

Step 31 recorded the *requested* pose: the view said sitting
as soon as the pulse went out, and if the simulator refused
the sit (no sit target, a no-sit parcel) the view still said
sitting. The simulator answers every sit through the
AvatarAnimation echo — the active animation set for our own
avatar — and this step listens for it, so the view says what
the grid says, not only what the wearer asked for.

## The echo, as the trunk has it

`AvatarAnimation` (High 20, Trusted, Zerocoded): the avatar
id, a count, then one animation UUID + AnimSequenceID per
active animation. The vendored trunk already decodes it
(`Messages.parse`, `Incoming.AvatarAnimation`) — the connect
never routed it anywhere, so it fell into the dispatch's
`else` arm until now. The trunk's `AvatarAnimations` table
(`llcharacter/llanimationstates.cpp`) classifies the set:
SIT_GROUND ids (`ANIM_AGENT_SIT_GROUND`,
`ANIM_AGENT_SIT_GROUND_CONSTRAINED`) mean sitting on the
ground, SIT ids (`ANIM_AGENT_SIT`, `ANIM_AGENT_SIT_FEMALE`,
`ANIM_AGENT_SIT_GENERIC`) mean sitting on an object, any
other set means standing. The base reads sittingOnPrim from
the seat root of the self avatar's parent chain; the shell
classifies from the animation ids, which is the same truth
one step removed — the sit animations only play while seated.
An empty set confirms nothing: the simulator sends the full
active set, and an empty one carries no posture information,
so it leaves the last confirmation standing rather than
claiming the avatar stands.

## What landed

- `VrSitState` (pure Kotlin, `xr/VrSit.kt`): `confirmedPose`
  (`SitPose?`, null while no echo has confirmed anything
  since the last request) + `confirmedAtMs` (wall clock, as
  the activity passes it) + `withEcho(animations, nowMs)`
  (classifies through the trunk's `AvatarAnimations` at 0
  m/s — the echo carries no speed, so the ids alone decide;
  an empty set returns the state untouched) +
  `confirmationLine` ("" while standing with nothing to
  confirm, "WAITING FOR THE GRID" while a sit or stand is
  requested but unconfirmed, "CONFIRMED BY THE GRID" once
  the echo agrees, "GRID SAYS ..." when the echo disagrees
  — the grid's word, not the request's). A new request
  (`afterSitOnGround` / `afterStandUp` / `afterSitOnObject`)
  clears the confirmation until the next echo, so the view
  never shows a stale "CONFIRMED" for a pose the wearer has
  already re-asked. `stateLine` now shares one `lineFor`
  helper with the confirmation line.
- `VrSitPanel.kt`: the confirmation line drawn centred under
  the state line (y ~100, between the state line at y 64 and
  the toggle at y 144), in the secondary text colour — blank
  while standing with nothing to confirm, so the view stays
  quiet there.
- `RegionConnect` (`session/RegionConnect.kt`):
  `onAvatarAnimation` listener + the dispatch arm for
  `Incoming.AvatarAnimation` (after the wearables arm, the
  same null-means-dropped discipline as every other
  listener).
- `QuestVrActivity.kt`: the `onAvatarAnimation` callback
  (our own avatar only — an update for another avatar is
  ignored, the same filter as the wearables listener —
  feeding the echo into `sitState.withEcho` with
  `System.currentTimeMillis()` and re-rendering the status
  on the UI thread) + `sitLine()` reading the confirmed pose
  when one stands, else the requested one (the grid is the
  truth about the avatar; the sit view carries the detail —
  WAITING / CONFIRMED / GRID SAYS — the flat line carries
  the pose). The sit view reads `sitState` live each frame,
  so the confirmation appears on the next frame after the
  echo, with no explicit refresh.
- `tools/ProbeHarness.kt` section 86 (9 checks, harness
  1400 total): the echo confirms ground sit / object sit /
  standing from the trunk's own animation UUIDs, an empty
  set confirms nothing, a new request clears a confirmation,
  a disagreeing echo names what the grid says, the render
  draws the confirmation line in its band (y 95..115 —
  the state line and the toggle both sit outside it, so the
  band isolates the line), and the connect delivers the echo
  to its listener (and drops it silently without one).
- The `SceneStore`'s `applyAvatarAnimation` is still unwired
  — nothing feeds the store's per-avatar animation map, so
  this step feeds the sit state only, not the store. Wiring
  the store (other avatars' posture display) is a later
  step, not this one's.

## Verification

- Full run (bare `bash .../verify.sh`, no redirect, no
  decoration): harness 1400/1400, 0 failures (9 new
  section-86 checks); Android compile clean; NDK compile clean
  (real + stub); host probe 5/5 + 4/4, session 23/23 + 25/25,
  swapchain 17/17 + 18/18, copy 22/22 + 23/23, frame 19/19 +
  20/20, sample 19/19 + 20/20, filament 13/13 + 19/19, quad
  36/36 + 37/37, face 18/18 + 19/19. (Verified Dec 6, 2026 —
  verify run 1, exit 0, "M2 verify OK".)

## Still owed

- First run on a Quest (a real sit on the ground, a stand,
  a sit on a touched chair, the toggle re-sending after a
  lost packet, the flat status line naming the seat).
- A sit offset for the object sit: the request carries zero
  for now, the base's default — a chair whose sit target
  sits away from its origin needs the offset the sim offers.
- Sitting on the ground while flying: the base sends the
  flag regardless, and the sim decides — whether the view
  should refuse it while the fly toggle is on is a later
  call, not this step's.

## Step 351 — the object-sit handshake completes (Dec 14, 2026)

Step 351 landed Dec 14, 2026 (remote e094167a40be25fca030126d7ea55741d65db69b).

Survey: the never-called outbound builders re-run (44
with no caller outside Messages.kt). Most are trunk-unused
too (object-build, parcel, classified/pick edit family —
proven drops, no surface here). One was not:
`Messages.agentSit` (AgentSit, High 7) — the trunk calls
it, this shell never did, and its inbound twin
AvatarSitResponse (High 21) had no Msg id, no decode and
no dispatch arm at all. So SIT ON OBJECT sent
AgentRequestSit and stopped: the grid's approval was
dropped on the floor and the sit never completed, and a
refusal left the view claiming a seat the grid denied.
Step 32's animation echo could only ever confirm a sit
the handshake had already finished.

Now, mirroring the trunk's
`ViewerSession.onAvatarSitResponse` / `confirmSit`:

- Wire.kt gains `Msg.AvatarSitResponse = high(21)`;
  Messages.kt gains the `Incoming.AvatarSitResponse`
  record and its decode, field-for-field with the trunk
  (target, autopilot, sit position/rotation, camera eye/at
  offsets, force-mouselook). SEAM entry owed and written.
- Pure model in VrSit.kt: `sitResponseOutcome(pending,
  response)` — CONFIRM only when the approval names the
  pending target, REFUSED on the null target, STALE for
  unsolicited/mismatched approvals (stricter than the
  trunk, which confirms any non-null target: a stale reply
  must never seat the avatar somewhere unasked).
  `VrSitState.withSitRefused` falls back to standing,
  grid-confirmed, touched target standing for retry.
- RegionConnect records the pending target in
  `requestSitOnObject` (latest tap wins), answers a
  CONFIRM with `Messages.agentSit` exactly once, reports
  CONFIRM/REFUSED through the new `onSitResponse`
  callback, drops STALE silently, and clears the pending
  target on ground-sit, stand-up and disconnect.
- The activity, on REFUSED, drops the requested seat and
  shows UNABLE TO SIT ON OBJECT (the trunk's notice
  wording, panel-cased) instead of claiming the seat.

Not run: the autopilot walk-to-sit. When the grid sets
AutoPilot the trunk walks to the sit position before
confirming; here the target is the last grabbed object,
already in reach, so the confirm goes out at once and the
grid is the final arbiter if it is not. Camera offsets /
force-mouselook are decoded and carried but not yet
applied to the VR rig — a later step. Harness section
405, 10 checks, 4787 total. UNVERIFIED-ON-DEVICE until a
real Quest sits on a chair.

## Step 353 — the sit camera offsets, named (Dec 14, 2026)

Step 353 landed Dec 14, 2026 (remote 6cfb4119ceda0af96c296d7378e63bedbd0a35ec).

Step 351 completed the handshake but dropped the
approval's camera half: AvatarSitResponse's camera eye
offset, camera at offset and force-mouselook ask were
decoded and carried, then ignored by the activity's
CONFIRM branch. A seat that wants its camera somewhere
specific (a vehicle, a pose ball, a mouselook ride) said
so and nobody listened.

Now `VrSitState.withSitConfirmed` records the offsets on
CONFIRM — only while an object sit is the requested
pose, so an approval arriving after the wearer stood is
stale in the model too — and the sit view names them in
the hint band (`SIT CAMERA EYE x y z AT x y z`, plus
MOUSELOOK when asked), fitted whole like the status
line. The record clears on stand, ground sit, a fresh
object-sit request and refusal; a fresh login starts
without one (the whole sit state resets).

The VR rig is deliberately not moved to the offset. In
a headset the wearer's tracked head is the camera;
teleporting it to a stock-viewer offset would fight
tracking and comfort, and force-mouselook has no VR
meaning to obey. Recording and naming what the grid
asked for keeps the seat's intent visible and honest —
the same never-fake-it rule as the head-gaze fallback —
without pretending the view complied. If a future step
offers an opt-in camera nudge, this record is its input.
Harness section 407, 10 checks, 4807 total.
UNVERIFIED-ON-DEVICE until a real Quest sits on a chair
that answers with camera offsets.
