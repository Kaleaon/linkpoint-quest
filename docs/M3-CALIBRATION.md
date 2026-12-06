# M3 — Pose calibration

Landed Dec 5, 2026 (UNVERIFIED-ON-DEVICE). The grid-facing yaw
re-bases onto the wearer's body: the wearer faces their chosen
forward and taps CALIBRATE, and the avatar's grid-facing body
yaw reads zero at that facing from then on.

## Why

The solved pose's yaw is relative to the runtime's LOCAL
play-space origin (docs/M3-SAMPLING.md) — the grid saw the
wearer's turns relative to wherever the headset thinks forward
is, not relative to the wearer's body or the avatar's facing.
This was the honest gap named in docs/M3-EGRESS-LAYER1.md
("Calibration / re-base"), docs/M3-LOCAL-DRIVE.md,
docs/M3-AVATAR-PROXY.md, and docs/M4-TOUCH-LOCOMOTION.md.
Until this chunk, the avatar's grid-facing yaw was whatever
the play space said at login.

## What lands here

**`PoseCalibration`** (`app/linkpoint/core/tracking/`, pure
Kotlin) — the offset that brings the calibrated facing to
zero:

- `calibrate(headYawRadians)` / `fromHead(head)` take the
  calibration from the live head yaw at tap time; the offset
  is `wrap(-headYaw)`.
- `apply(yaw)` is the calibrated yaw, wrapped to (-π, π].
- `isSet` is false for the zero offset (NONE) — "not set" is
  a real state, not a missing value; `degrees()` is the offset
  in whole degrees for the status line ("SET -37 DEG" — the
  panel's 5×7 font has no degree glyph, so the row spells it
  out).

**`PoseAgentUpdate`** — `poseRotations` / `agentUpdateWithPose`
take an optional `calibration` (default NONE, so every
existing caller is unchanged). The body yaw is the raw torso
yaw + the M4 snap-turn offset + the calibration offset,
wrapped. The head-relative rotation is computed against the
uncalibrated yaw (raw + snap-turn): calibration rotates the
whole avatar by the same amount, so the relative rotation is
invariant and must not move with it — the harness checks the
invariance explicitly. Calibration composes with snap-turn:
both shift the body yaw, and the head's world direction still
does not change when the wearer snap-turns without turning
their head.

**`RegionConnect`** — the optional `calibrationSource`
(`() -> PoseCalibration?`, null = no calibration), read in
`sendAgentUpdate` and passed to the posed builder. The
activity passes `{ poseCalibration }`.

**The CALIBRATE row** — a fourth row on the capture-settings
view (docs/M5-CAPTURE-TOGGLE.md), between the FACE row and
DONE (y 333 at 1024×512). It is not a toggle: it needs a live
head pose, not a capability, so it is always tappable. The
activity's click handler reads `frameLoop?.lastSolved` HEAD
joint yaw at tap time; with no solved frame yet (VR not
running) the press reports NO HEAD TRACKING YET on the status
line instead of inventing a facing. The row shows the
calibration's state (NOT SET, or SET with the offset in
degrees, teal when set). The layout is the single source of
truth for the pixels and the hit test, like the toggle rows.

**Activity wiring** — `poseCalibration` is `@Volatile`
(the region connect's IO scope reads it while the loop thread
writes it on a click), passed to the capture view's state so
the row's text follows it, and cleared on Exit VR: the
calibration belongs to one VR session, because the LOCAL
origin is re-established each time VR starts — an offset
measured against the old origin would face the avatar wrong.
It is never persisted: a stored offset would outlive the play
space it was measured against.

## What does NOT change

- **The local avatar's bones are NOT calibrated.** The bone
  rotations stay raw — the mesh head is pinned to the tracked
  head and must keep the raw pose, or it would drift off it.
  What changed with the rig placement (M2 follow-up,
  docs/M2-RIG-PLACEMENT.md): the body is drawn in region space
  now, so its *entity rotation* carries the whole frame offset
  (snap-turn + calibration) — the same rotation as the camera —
  and the raw bones compose with it. Only the grid egress
  applies the offset to the body yaw; the entity rotation is
  what puts the body in the same space as the camera.
- **The snap-turn offset is untouched.** `AvatarTurn` still
  turns the mesh about the tracked head's vertical line; the
  calibration only shifts what the grid sees — and, since the
  rig placement, what the local body faces (its entity rotation
  is the frame offset, snap-turn + calibration).
- **LookAt still waits on the base surface.** Gaze is never
  folded into the head rotation here — eyes move relative to
  the head, the head rotation is the head pose only.

## Verification (host — no runtime, no headset)

- ProbeHarness section 52 (12 checks): NONE is zero / unset /
  identity; calibrate(90°) zeroes that facing; the ±π seam
  wraps (calibrate 170°, apply -170° reads +20°); fromHead
  reads the head's yaw; degrees round to whole degrees;
  poseRotations with a calibration zeroes the calibrated body
  yaw while the head-relative rotation is unchanged; the
  calibration composes with the snap-turn offset (body 30°,
  head relative -120°); the wire carries a zero body yaw;
  NONE produces bytes identical to the pre-calibration call;
  a RegionConnect with a calibration source sends calibrated
  posed AgentUpdates; the calibrate row is inside the panel
  and overlaps nothing; the capture render differs between
  the set and unset states.
- Harness total: 902 checks (was 890). Android compile clean,
  NDK compile clean (real + stub), host probe 5/5 + 4/4,
  session 23/23 + 25/25, swapchain 17/17 + 18/18, copy 22/22 +
  23/23, frame 19/19 + 20/20, sample 19/19 + 20/20, filament
  13/13 + 19/19, quad 36/36 + 37/37, face 18/18 + 19/19.

## Honest gaps (owed, not hidden)

- **Calibration is manual, once per VR session.** There is no
  auto-calibrate at Enter VR (it would assume the wearer faces
  forward at that moment) and no re-calibrate gesture on the
  controllers — the panel row is the only trigger, so the
  wearer must open the capture view to take it.
- **No calibration feedback in-world.** The capture view's row
  and status line are the only confirmation; after login the
  panel is hidden, so a wearer who calibrated before login
  sees nothing in-world confirming the offset still stands.
  The flat status line does not name it either.
- **Nothing here has seen a live signal.** All of the above
  is host-verified against canned poses and fakes.
  UNVERIFIED-ON-DEVICE until a real Quest runs it.
