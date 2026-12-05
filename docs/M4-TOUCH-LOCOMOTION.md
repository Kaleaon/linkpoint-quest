# M4 — Touch input + thumbstick locomotion, step 1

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

## What does NOT ride this path

- **The local avatar mesh does not turn with the snap-turn
  offset yet.** The driven bones are parent-relative, so a
  snap-turn changes nothing the local mesh draws — the wearer's
  own body in-world keeps the physical facing while the grid
  already sees the turn. Applying the offset to the local avatar
  (the world-scene anchor / entity transform) is the next M4
  chunk, not this one.
- **Panel interaction is not here.** The M2 quad panels show the
  login form; Touch-driven panel buttons (laser pointer + click)
  are a later M4 chunk.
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
- **Nothing here has seen a live signal.** The actions, the
  bindings, the suggestion fallback, and the per-frame reads
  are host-verified against the stock loader (which has no
  runtime) — the real Touch profile on a Quest is the first
  run that proves any of it. UNVERIFIED-ON-DEVICE until a real
  Quest runs it.

## Verification (host — no runtime, no headset)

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
