# M6 parity, step 31 — sit down / stand up

Landed Dec 6, 2026 — remote: TBD (filled by the docs follow-up after landing) (UNVERIFIED-ON-DEVICE).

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

## Still owed

- First run on a Quest (a real sit on the ground, a stand,
  a sit on a touched chair, the toggle re-sending after a
  lost packet, the flat status line naming the seat).
- The grid-confirmed sit state: the shell does not listen
  for the AvatarAnimation echo yet, so the pose is the
  requested one — if the simulator refuses a sit (no sit
  target, a no-sit parcel), the view still says sitting.
  Listening for the echo (the base's sittingOnPrim rule)
  turns the state line into a confirmed one.
- A sit offset for the object sit: the request carries zero
  for now, the base's default — a chair whose sit target
  sits away from its origin needs the offset the sim offers.
- Sitting on the ground while flying: the base sends the
  flag regardless, and the sim decides — whether the view
  should refuse it while the fly toggle is on is a later
  call, not this step's.
