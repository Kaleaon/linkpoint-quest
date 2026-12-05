# M4 — Touch input + thumbstick locomotion + panel interaction

Landed Dec 5, 2026 (UNVERIFIED-ON-DEVICE). The first M4 step:
the Touch controllers' thumbsticks + face buttons are live input,
and the left stick walks the avatar — the input the M3 capture
sampling deliberately left out (it read grip / aim poses +
trigger / grip floats only).

## What the grid actually carries

Second Life / OpenSim movement is the `AgentUpdate` control
flags (the vendored `AgentControl` bits in the trunk's `Wire.kt`
— AT_POS / AT_NEG / LEFT_POS / LEFT_NEG / UP_POS / UP_NEG /
FAST_AT / FAST_LEFT / FLY / …). The trunk's idle loop sends one
AgentUpdate per second with zero flags. This chunk extends the
same update with the Touch input at grid rate — nothing new is
invented on the wire.

## What lands here

**Native touch actions** (`app/src/main/cpp/xr_sample.*`):
the capture action set gains five actions — `thumbstick_x` /
`thumbstick_y` (float, per hand), `primary_button` /
`secondary_button` / `menu_button` (boolean, per hand) — and the
Touch profile suggestion grows 8 → 17 bindings (the original 8
plus `/user/hand/{left,right}/input/thumbstick/{x,y}`,
`{left}/x/click`, `{right}/a/click`, `{left}/y/click`,
`{right}/b/click`, `{left}/menu/click`). A runtime that rejects
the full set falls back to the original 8 — controllers live
without touch, the sample reads zeros for the thumbstick +
buttons, and the create reason says so. A touch-action creation
failure likewise never takes the controllers down. The sample
reads the touch values only when the full suggestion landed
(`touch_created`).

**The wire** (`xr_sample_jni.cpp`): the sample wire grows
371 → 377 fields — the 6 touch fields ride at the tail (per
controller: thumbstick X, thumbstick Y, button bitmask; LEFT
then RIGHT), so the established offsets never shift. The Kotlin
parser (`NativeXrSample.kt`) reads the tail after the body and
treats a garbage tail field as malformed like any other garbage
field. The button bits: 1 primary (A right / X left), 2
secondary (B right / Y left), 4 menu (left only).

**`TouchLocomotion`** (`app/linkpoint/quest/xr/`, shell-owned,
pure Kotlin) — the Touch → locomotion state machine, one
instance per VR session, owned by the capture sampler:

- Left thumbstick: Y is forward / back (stick-up +Y is forward,
  the OpenXR convention), X is strafe (stick-right +X is right).
  Dead zone 0.15; full deflection past 0.85 runs (FAST_AT /
  FAST_LEFT). Diagonal deflection sets both flags.
- Right thumbstick X: snap turn, 30° a step, 250 ms cooldown,
  re-armed by returning under 0.3 — holding the stick over never
  repeats. Stick-right turns right: the yaw offset decreases, in
  the avatar-local convention (yaw from +X toward +Y).
- Right thumbstick Y: fly up / down, only while flying — ignored
  on the ground.
- A (right primary): jump on the ground, rise in the air — a
  latched UP_POS (1.2 s, so the 1 Hz AgentUpdate loop is
  guaranteed at least one update carrying the press).
- B (right secondary): toggles flying — the FLY flag rides the
  update while flying.
- X / Y (left primary / secondary) and menu are reported in the
  state and unbound in this chunk — no action, no flag.

**Wiring** — the sampler steps the model once per sampled frame
(`CaptureSampler.lastLocomotion`); the frame loop mirrors it to
a volatile `lastLocomotion`; the activity passes it to
`RegionConnect` as `locomotionSource` (next to `poseSource`).
`sendAgentUpdate` reads the intent: a fresh intent's control
flags go on the wire (posed and idle updates alike), and its
snap-turn yaw offset turns the posed body yaw
(`PoseAgentUpdate.agentUpdateWithPose` gains `yawOffsetRadians`;
the head rotation stays relative to the turned body, so the
head's world direction does not change when the wearer
snap-turns without turning their head). A stale intent sends
zero movement flags — but its yaw offset is accumulated state
and is still applied, so the avatar does not snap back when the
input goes quiet. `agentUpdatesWithMovement` counts updates
that carried non-zero flags. The activity's status line reports
flying and the accumulated yaw offset when either is non-zero.

## Step 2 — the snap-turn offset on the local avatar mesh

Landed Dec 5, 2026 (UNVERIFIED-ON-DEVICE). Step 1 turned the
grid's avatar (the posed body yaw in `AgentUpdate`) but left
the wearer's own body in-world facing the physical direction —
grid and local disagreed by every snap turn. This step closes
that: the local avatar turns by the same yaw offset, read once
per frame from the frame loop's mirrored locomotion intent
(`FrameLoop.lastLocomotion`), so body, attachments, and proxy
all turn by the same amount in the same frame.

**The pivot is the tracked head's vertical line**
(`AvatarTurn`, `app/linkpoint/core/tracking/`, pure Kotlin):
the mesh head stays pinned to the tracked head position while
the body turns beneath it — the head's world direction does
not change when the wearer snap-turns without turning their
head, the same rule the grid side keeps. That is the price of
the head anchor (`BridgedPose.anchorFor` lands the mesh head
on the rig head): the feet swing by the head–pelvis horizontal
offset (a few centimetres while standing), where the grid
avatar turns about its position instead. A zero offset is exact
identity — the avatar faces play-space +X, as before.

**What turns, and how:**

- **System body** (`SkinnedAvatarMesh`): `update` gains a
  `rotation` (default identity). The scene passes the turned
  anchor (`AvatarTurn.rotateAboutVertical(anchor, rigHead,
  yaw)`) with the turn rotation, so the mesh head lands on
  the tracked head and the body turns beneath it. A turn
  never rebuilds the entity — the rotation rides the per-frame
  entity transform. The bone palette is untouched: it lives in
  rig space, and the entity transform maps rig space to world,
  so the rotation composes on the entity, not in the bones.
- **Worn-mesh attachments** (`planWornMeshDraw`): the plan
  gains `yawOffsetRadians` + `turnPivot` (the tracked head).
  Each entry's world position rotates about the pivot's
  vertical line and its world rotation pre-multiplies by the
  yaw, so an attachment turns with the body it is worn on.
  A zero offset, or a null pivot, plans the entry unturned —
  the pivot is what the plan cannot invent. The draw
  (`WornMeshDraw.applyTransform`) already sets the entity
  transform from the plan's world position + rotation, and
  the rigged palettes (rig space, from the unturned pose)
  stay valid for the same reason as the body's.
- **Pose proxy** (`SyncedWorldScene`): each part's centre
  rotates about the tracked head's vertical line and its
  rotation pre-multiplies by the yaw — the same turn the mesh
  and the attachments take, so the fallback never disagrees
  with the body it stands in for.

**Wiring** — the scene gains `yawOffsetProvider`
(`frameLoop?.lastLocomotion?.yawOffsetRadians ?: 0f`, wired
in `QuestVrActivity` next to `avatarPoseProvider`). The
world objects the sync draws are NOT turned — they are world
objects, correctly unturned; only the wearer's own avatar
turns.

## Step 3 — panel interaction: laser pointer + click

Landed Dec 5, 2026 (UNVERIFIED-ON-DEVICE). Step 2 turned the
wearer's body with the snap turn; the login panel was still
display-only — the wearer could see the form but not point at
it. This step lands the interaction layer: a laser pointer from
the Touch controllers, a hover in panel UV, and a click on the
trigger's press edge, all in LOCAL space against the quad the
frame loop submits.

**The ray** (`panelRayHit`, `app/linkpoint/quest/xr/PanelPointer.kt`,
pure Kotlin): the aim ray — origin = the controller's aim
position, direction = its aim orientation applied to -Z (the
OpenXR aim convention) — against the panel plane (centre +
normal = the panel orientation's +Z, which faces the wearer).
The strike's local x / y become UV: u left → right, v top →
bottom (the texture's top row is the panel's +Y edge). A hit is
null when the aim is invalid, the ray is parallel to the panel,
the panel is behind the ray, the ray strikes the back face (the
panel is one-sided — a controller past it does not point at it),
or the strike falls outside the quad. The panel pose comes from
`placePanelInFrontOfHead` on the same head pose the frame loop's
layer is built from, so the hit matches the submitted quad
exactly.

**The pointer** (`PanelPointer`, same file): one instance per VR
session, stepped by the capture sampler once per sampled frame
from the controllers' aim poses + triggers + the head pose — but
only while a panel is up (`panelGeometry` + `panelActive`; a
hidden panel clears the state, so the laser vanishes with the
panel and no click can fire at a panel that is not there). While
hidden the pointer idles: its trigger edges keep tracking, so a
press held through a hide / show fires nothing when the panel
returns. Hand rule: when both hands hover, the nearer hit points
(the wearer points with the closer hand); a tie goes to the right
hand, the conventional pointer hand. When neither hovers, the
laser still draws — from the right hand's aim when valid, else
the left's — ending at 3 m, so the wearer sees where they point
even off-panel. With no valid aim at all there is no laser and no
hover.

**The click**: the trigger's press edge (rising past 0.75) while
the same hand hovers fires one click — the hover UV, the hand,
the sample time — recorded (`clicks` + `lastClick`) and reported
on the status line ("panel hover (0.42, 0.61)", "clicked (0.42,
0.61) ×2"). A held trigger never repeats (the trigger must fall
under 0.25 to re-arm), and a press that starts before the hand
hovers fires nothing when it lands on the panel — the edge, not
the level, is the click. Both hands' edges are tracked every
frame, hovering or not, so the rule holds across hand switches
too.

**The laser** (`planPanelLaser` + `SyncedWorldScene`): the beam
as a scene plan — the shared unit cube scaled to (length, 5 mm,
5 mm) with its +X along the beam, in a teal appearance (the
panel border's colour) — drawn by one entity, created once and
re-transformed per frame, removed when there is no beam. It
draws before anything in `updateAvatar` that can early-return:
the panel is up before login, when there is no driven pose yet,
and the laser matters most then.

**Wiring** — the sampler gains `panelGeometry` + `panelActive`
(the activity passes `VrPanelGeometry.DEFAULT` — the same
default the panel controller is built with — and
`panelController?.visible == true`); the frame loop mirrors
`capture.lastPointer` to `lastPanelPointer` (volatile, like
`lastLocomotion`); the scene gains `panelLaserProvider` (the
activity gates it on the panel's visibility); the status line
gains `pointerLine`.

## What a click does (honestly)

The panel still shows the M2 placeholder pixels — it has no
fields yet — so a click is an event, not an action: it is
recorded and reported, and the View → texture chunk wires clicks
to the form's fields. Clicking the placeholder does not log in,
focus anything, or type — the status line reports the click, it
does not claim a login. The laser + hover + click plumbing is the
interaction layer; the form content is the follow-up that gives
clicks a target.

## What does NOT ride this path

- **The live login form's pixels (View → texture) are not
  here.** The panel shows the placeholder until that lands; a
  click is an event the form-content chunk wires to fields,
  not an action today (see "What a click does" above).
- **Calibration is not here.** The avatar root is still the
  LOCAL origin (docs/M3-SAMPLING.md) — the pose's yaw is
  relative to the play-space origin, not calibrated to the
  wearer's body. The snap-turn offset adds to that yaw; it does
  not re-base it.

## Honest gaps (owed, not hidden)

- **Thumbstick axis signs are the OpenXR convention, not a
  measured fact.** +Y forward / +X right is what the spec's
  Touch profile says; a real Quest confirms it (or flips it in
  one place: `TouchLocomotion.step`).
- **The jump latch length is a guess at the sim's behaviour.**
  A 1.2 s UP_POS hold guarantees the press reaches an
  AgentUpdate; whether a held UP_POS re-jumps on landing is a
  first-run-on-grid tuning item, and the latch is the knob.
- **The local turn pivots on the head, the grid turn on the
  position.** The wearer's feet swing a few centimetres around
  the head's vertical line on a snap turn, where the grid
  avatar turns in place about its position. Standing still the
  head is nearly above the pelvis, so the swing is small; a
  lean makes it bigger. Turning the local body about the pelvis
  instead would break the head anchor (the mesh head would no
  longer land on the tracked head) — the head is the tracked
  truth, so the head wins.
- **Nothing here has seen a live signal.** The actions, the
  bindings, the suggestion fallback, and the per-frame reads
  are host-verified against the stock loader (which has no
  runtime) — the real Touch profile on a Quest is the first
  run that proves any of it. UNVERIFIED-ON-DEVICE until a real
  Quest runs it.
- **The aim pose's -Z forward is the OpenXR convention, not a
  measured fact.** The spec says the aim pose looks down -Z;
  a real Quest confirms the laser leaves the controller the
  way the ray says (or flips it in one place:
  `panelRayHit`).
- **The trigger thresholds (0.75 press / 0.25 release) are a
  guess at the trigger's travel.** A real Quest confirms a
  full squeeze crosses 0.75 and a relaxed finger falls under
  0.25; the constants are the knob.
- **The laser is a beam, not a cursor.** It ends at the hit
  point (or 3 m off-panel) with no hover highlight on the
  panel itself — the placeholder pixels cannot change per
  frame, so a hovered panel looks the same as an unhovered
  one until the View → texture chunk lands. The status line
  is the only hover readout today.

## Verification — step 3 (host — no runtime, no headset)

- ProbeHarness section 37 (20 checks): the ray hits the panel
  centre (u = v = 0.5, 1.2 m); the four edges map to the UV
  edges (left u = 0, right u = 1, top v = 0, bottom v = 1); a
  ray past the edge, parallel to the panel, away from it, or
  from behind it misses; an invalid aim is no hover and no
  laser; a trigger press while hovering fires exactly one click
  with the hover UV and the right hand; a held trigger never
  repeats; release re-arms the next press; a press while not
  hovering fires nothing; a press that starts off-panel fires
  nothing when it lands on-panel; the nearer hand wins, a tie
  goes right; the laser ends at the hit while hovering and at
  3 m off-panel; the laser plan aims the cube along the beam
  (centre, length, thickness, +X along the ray) and rejects a
  degenerate beam; the sampler steps the pointer only while the
  panel is up; the frame loop mirrors the sampler's state (hover
  u = 0.72, v = 0.5); reset clears the clicks and the trigger
  state.
- Harness total: 642 checks (was 622). Android compile clean,
  NDK compile clean (real + stub), host probe 5/5 + 4/4,
  session 20/20 + 22/22, swapchain 17/17 + 18/18, copy 22/22 +
  23/23, frame 19/19 + 20/20, sample 18/18 + 19/19, filament
  13/13 + 19/19, quad 34/34 + 35/35.
- One fix between verify runs: the first run failed one check —
  my "press while not hovering" expectation was wrong (the left
  controller at the origin hovered the panel, so hovering was
  true — the pointer was correct; the check now points both
  hands off-panel). No source change.

## Verification — step 2 (host — no runtime, no headset)

- ProbeHarness section 36 (14 checks): zero yaw is identity
  for a point and for a rotation; +30° rotates +X toward +Y
  and −30° toward −Y; the pivot point itself does not move;
  the turn rotation composes on the outside (`yawOf` adds the
  offset, wrapped); the turned anchor + turned head rotation
  keep the mesh head pinned to the tracked head; the pelvis
  moves with the body (a leaned pose proves it); the draw plan
  turns a READY attachment's world position about the head
  pivot and pre-multiplies its rotation; zero yaw leaves the
  plan unchanged; no pivot turns nothing; a proxy limb keeps
  its distance from the head line while its angle and rotation
  gain the offset; the locomotion intent's snap-turn offset
  turns the local avatar and keeps the head pinned; 180°
  flips the facing.
- Harness total: 622 checks (was 608). Android compile clean,
  NDK compile clean (real + stub), host probe 5/5 + 4/4,
  session 20/20 + 22/22, swapchain 17/17 + 18/18, copy 22/22 +
  23/23, frame 19/19 + 20/20, sample 18/18 + 19/19, filament
  13/13 + 19/19, quad 34/34 + 35/35.

## Verification — step 1 (host — no runtime, no headset)

- ProbeHarness section 35 (19 checks): the old 371-field wire
  is malformed; a garbage tail number / button mask is
  malformed; centred sticks send no flags; the dead zone
  swallows small deflections; forward / back / strafe map to
  the AT and LEFT flags; full deflection runs (FAST_AT /
  FAST_LEFT, diagonal sets both); snap turn right steps −30°
  once per arm (held stick does not repeat, re-arm + cooldown
  gates the second step); snap turn left steps +30°; the
  cooldown paces repeated steps; B toggles flying on and off
  (a held B does not re-toggle); right-stick Y flies up / down
  only while flying; A latches the jump for 1.2 s, then expires;
  X / Y / menu are reported but unbound; the freshness window
  matches the pose rule; the yaw offset turns the posed body
  (+30° body, −30° head-relative); the region connect sends
  posed updates carrying the move flags + the yaw offset
  (`agentUpdatesWithMovement ≥ 1`); a stale intent sends zero
  flags but keeps the yaw offset; the frame loop mirrors the
  sampler's intent (AT_POS + FAST_AT at full deflection).
- Harness total: 608 checks (was 589). Android compile clean,
  NDK compile clean (real + stub), host probe 5/5 + 4/4,
  session 20/20 + 22/22, swapchain 17/17 + 18/18, copy 22/22 +
  23/23, frame 19/19 + 20/20, sample 18/18 + 19/19, filament
  13/13 + 19/19, quad 34/34 + 35/35.
