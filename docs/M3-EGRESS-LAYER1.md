# M3 — Grid egress Layer 1, shell half

Landed Dec 4, 2026 (UNVERIFIED-ON-DEVICE). The solved pose goes
somewhere now: the region connection's AgentUpdate path carries
the solved head + torso at grid rate. This is the shell half of
Layer 1 (spec: tracking-spec.md chunk 2) — the LookAt half is
still owed, and it is blocked, not forgotten (below).

## What the grid actually carries

Second Life / OpenSim has no raw bone-streaming surface. The
per-frame avatar signal the protocol does carry is the
`AgentUpdate` message: a body rotation and a head rotation
(relative to the body), plus the camera position / axes that
drive the simulator's interest list. The trunk's idle loop
sends one AgentUpdate per second with a body yaw and an identity
head rotation. Layer 1 extends that same update with the solved
pose — nothing new is invented on the wire.

## What lands here

**`PoseAgentUpdate`** (`app/linkpoint/quest/session/`, shell-owned,
pure Kotlin) — the pose → AgentUpdate mapping:

- Body rotation: the torso's yaw — the CHEST joint's yaw
  (the torso estimator's lagged head-yaw follow,
  docs/TRACKING.md), falling back to TORSO, then PELVIS.
- Head rotation: the HEAD joint's rotation with the body yaw
  removed (`yawQuat(-bodyYaw) * head.rotation`), per the SL
  protocol — AgentUpdate HeadRotation is relative to the body
  rotation. The vendored builder's identity head quat with a
  body yaw says the same thing.
- Wire honesty: the simulator sends only x, y, z per quaternion
  and derives w as +sqrt(1 − x² − y² − z²) (see
  `Quat.fromPacked`) — so a transmitted quaternion must have
  w ≥ 0. The builder normalises and negates the whole
  quaternion when w < 0 (the same rotation, the representable
  sign). A pose without a torso joint or without a head joint
  returns null — the caller sends idle, never a half-posed
  update.
- Freshness: a solved frame counts as fresh for 2 s
  (`POSE_MAX_AGE_NS`), with 250 ms of future skew allowed —
  the runtime's predicted display time runs about a frame
  ahead of the sample, so a pose dated a few tens of ms ahead
  is normal. Older, or further ahead, is stale and sends idle.

**`RegionConnect`** — the idle update carries the pose when
one is fresh: new optional constructor params `poseSource`
(`() -> SolvedFrame?`, null = no pose egress at all) and
`poseClock` (injected for the harness; `System.nanoTime()` on
device — the same monotonic clock domain as the runtime's
predicted display time). `sendAgentUpdate` tries the posed
update first and falls back to the vendored idle builder;
`agentUpdatesWithPose` / `agentUpdatesIdle` count which path
each update took. The handshake-time updates pose too, once
VR is running — a connect before Enter VR has no pose source
yet and stays idle, exactly as before.

**Wiring** — the activity passes `poseSource = {
frameLoop?.lastSolved }` when it creates the region connect
at login. The loop's `lastSolved` is now `@Volatile`: the
region connect's coroutine reads it while the loop thread
writes it. The camera position / axes in the update are
unchanged from the trunk's idle update (camera at the avatar,
fixed +X/+Y/+Z axes) — the camera drives the simulator's
interest list, not the avatar, and changing it is a
streaming-behaviour change for a later chunk, not this one.

The vendored `Messages.agentUpdate` is NOT edited — the seam
stays byte-identical to the trunk (docs/SEAM.md). The posed
builder writes the same wire field order with the posed
rotations in the two quat slots; an identity pose produces
bytes identical to the idle builder's.

## What does NOT ride this path

- **Gaze.** The gaze yaw/pitch in the solved frame does not
  touch the head rotation — eyes move relative to the head,
  the head rotation is the head pose only. Gaze drives the
  local eye bones and the grid LookAt, and LookAt rides the
  base gaze→LookAt surface (docs/EYE-TRACKING.md: lands in
  linkpoint-base commonMain first, with the protocol's own
  throttling owned by the core, then this shell consumes it).
- **Arms, hands, legs.** The protocol has no surface for
  them in AgentUpdate — they wait for Layer 2
  (Linkpoint↔Linkpoint pose stream) and Layer 3 (procedural
  animation assets). Nothing here implies stock viewers see
  more than a turning body and head.

## Blocked: the base gaze→LookAt surface

The base half of Layer 1 cannot land from this job's tree.
`~/workspace/linkpoint-repos-work/base-seed/` is diverged from
the linkpoint-base remote: remote main is `f251ca87`
(Dec 1, 2026, tree `011150cc`), and that commit is not present
in the local repo at all (no remote configured, `git cat-file`
fails) — the local main sits at `c7a163f` with the base
work-queue's own unpushed commits on top (Accept-In core,
automated bug/log reporting diagnostics). Building the surface
on that line would land another workstream's queue, and
pushing it would violate the sync gate (a push must build on
the current remote head). Syncing base-seed onto remote main
belongs to the linkpoint-base workstream, not this job. When
that sync lands, the surface is: a pure commonMain function
mapping (head rotation + gaze yaw/pitch in head space) to the
AgentUpdate head rotation + a world-space LookAt target, with
the grid-rate throttle owned by the core — and this shell
vendors/consumes it the way it consumes the trunk seam, with
the gaze hook in `PoseAgentUpdate` as the consumption point.
Until then the shell half stands on its own: other residents
see the wearer's body and head turn; the eyes stay local.

## Verification (host — no runtime, no headset)

- ProbeHarness section 25 (11 checks): identity pose produces
  bytes identical to the idle builder; body yaw 90° with head
  identity carries head-relative −90°; head yaw matching body
  yaw is identity relative; head pitch passes through
  relative; a w-negative head quaternion is negated on the
  wire (and `fromPacked` reconstructs it); a pose without a
  head, or without a torso, sends nothing; the TORSO joint
  falls back as the body-yaw source; the freshness window
  (fresh at the timestamp, stale 2 s + 1 ns later, 250 ms of
  future skew allowed, 1 s ahead stale); the region connect
  sends posed AgentUpdates from a fresh frame
  (`agentUpdatesWithPose ≥ 1`, every update parses to the
  posed quats); a stale pose sends idle updates only
  (`agentUpdatesWithPose == 0`, every update parses idle).
- Harness total: 424 checks (was 413). Android compile clean,
  NDK compile clean (real + stub), host probe 5/5 + 4/4,
  session 20/20 + 22/22, swapchain 17/17 + 18/18, copy 22/22 +
  23/23, frame 19/19 + 20/20, sample 18/18 + 19/19, filament
  6/6 + 10/10.

## Honest gaps (owed, not hidden)

- **Calibration / re-base:** the avatar root is the LOCAL
  origin (docs/M3-SAMPLING.md) — the pose's yaw is relative
  to the play-space origin, not calibrated to the wearer's
  body or the avatar's facing. Until a calibration step
  lands, the grid sees the wearer's turns relative to
  wherever the headset thinks forward is. **Now landed —
  docs/M3-CALIBRATION.md:** the wearer faces their chosen
  forward and taps CALIBRATE on the capture-settings view;
  the grid-facing body yaw re-bases onto that facing, the
  head-relative rotation is unchanged by it, and the offset
  clears on Exit VR.
- **LookAt:** the base surface, blocked as above. The eyes
  other residents see do not move with the wearer's gaze
  yet — the head turns, the gaze stays local.
- **Nothing here has seen a live signal.** All of the above
  is host-verified against canned wires and fakes.
  UNVERIFIED-ON-DEVICE until a real Quest runs it.
