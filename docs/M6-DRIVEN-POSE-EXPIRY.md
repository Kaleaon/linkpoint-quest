# M6 step 841 — a frozen driven pose expires when the capture feed dies

UNVERIFIED-ON-DEVICE.

## Survey

The last candidate from steps 838–840's audit of the
capture feed for state that stands forever when sampling
stops. The face expires at 500 ms, the object drag and
the panel pointer now expire too, the posed AgentUpdate
refuses a stale pose at egress, and locomotion intent is
freshness-gated. The driven local-avatar pose had no
equivalent:

`LocalAvatarDrive.drive` only runs on a solved frame, so
if the capture sample then fails for good — native error,
tracking lost — `FrameLoop.lastDriven` stands forever.
The world scene keeps drawing the frozen avatar, its eyes
still claiming tracked, and the status line keeps
counting its bones. A drive that keeps throwing on fresh
samples froze it the same way. The solved mirror stood
with it: calibration could take its facing from a head
nobody sampled any more, and the follow / walk-to-sit
ticks and the world-sound listener kept reading that
head. (Grid egress was already safe — the posed
AgentUpdate refuses a stale pose.)

## What landed

- `DRIVEN_POSE_MAX_SAMPLE_GAP_NS` = 500 ms +
  `drivenPoseExpired(pose, nowNs)` (LocalAvatarDrive.kt),
  matching the face frame's, the object drag's and the
  panel pointer's windows: brief dropouts at 72–90 Hz
  keep the pose exactly as before; a lost feed does not.
  The pose is dated by its solved frame
  (`LocalAvatarPose.drivenAtNs`), a clock that ran
  backwards expires too, and no pose standing is never
  expired. A starting value to tune on-device.
- `CaptureSampler.expireStaleSolved(nowNs)`: past the
  window the sampler's `lastSolved` drops, so no local
  reader can read the stale head back.
- FrameLoop, after the drive (6d) and before the capture
  indicator (6e): on a failed sample the solved mirror
  expires with the sampler's, and a driven pose past the
  window clears, counted in `framesDrivenExpired`. It
  runs after the drive, so a drive that keeps failing on
  fresh samples expires the same way a dead feed does; a
  successful drive this frame is dated now and never
  expires. The scene stops drawing the frozen avatar and
  the status line stops counting its bones together;
  calibration answers NO HEAD TRACKING YET again instead
  of calibrating from a frozen head.

Shell-owned only; no trunk change, so no SEAM entry is
owed. No new wire: nothing is sent, the avatar simply
stops claiming a pose the feed no longer reports.

## Verification

Harness section 895, 10 checks
(tools/ProbeHarnessDrivenPoseExpiry.kt): window value,
brief dropout keeps the pose at the boundary, lost feed
expires it, no pose standing is a no-op, backwards clock
expires, a fresher drive refreshes the window, the
sampler drops its solved mirror past the window, the
frame-loop wiring (expiry after the drive, before the
indicator, counted, mirror cleared), the solved mirror
clearing only on a failed sample, and the pose dated by
its solved frame. `verify.sh` list updated (the harness
file joins the compile line).

## Still owed

First run on a Quest: whether 500 ms is the right window
(dropout bridging vs a frozen avatar on a dead feed) is
a device-tuning fact, like the face, drag and pointer
windows. The stale-capture audit's named candidates are
now all covered. Layer 2 / face social cues remain
blocked on the linkpoint-base gaze→LookAt surface.

## Landing

Step landed Dec 25, 2026: remote
5a76360f43b06832ef480e4b978bd6cf0db8ce40, tree
595c777eee3b4482fcf169c5d208c55b1de49409 verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200. Verify: whole `verify.sh`
run — harness PASS 9466 / FAIL 0 (section 895 all
10), Android compile passed, native 127 expected
(NDK gone). UNVERIFIED-ON-DEVICE.
