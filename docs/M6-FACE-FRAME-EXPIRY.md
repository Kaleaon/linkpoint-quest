# M6 step 838 — a lost face expires instead of freezing

UNVERIFIED-ON-DEVICE.

## Survey

Direction for this run was explicit: stop the discarded-result
WebView getter series (steps ~818-837) and land a genuinely
workable gap. Unchecked SCOPE items are all blocked on Quest
hardware, the linkpoint-base gaze→LookAt surface (Layer 2 /
face social cues / LookAt egress), or Joe (Layer 3, toggle
defaults, distribution). No TODO/FIXME stands in app/src.
Auditing the capture feed found a real bug instead:

`FaceSampler` kept the previous face on every failed sample
(invalid frame, audio refusal, native error) with no age
check anywhere — `FaceFrame.sampledAtNs` was written and
never read. `FrameLoop` mirrored that face into `lastFace`,
drove the avatar from it every frame, and planned the
capture indicator with `faceLive = toggles.face &&
lastFace != null`. So a face the cameras lost for good —
headset shifted, face occluded, tracker erroring — drove a
frozen expression indefinitely, and the persistent in-world
indicator (whose whole job is honest capture state,
docs/M5-CAPTURE-INDICATOR.md) kept claiming face-live.
The posed AgentUpdate already refuses a stale pose (2 s
freshness, docs/M3-EGRESS-LAYER1.md) and touch intent has
its freshness window; the face had no equivalent.

## What landed

- `FACE_FRAME_MAX_AGE_NS` = 500 ms and `faceFrameFresh`
  (FaceSampler.kt): fresh at sample time through the
  boundary, stale past it, and a future-stamped frame
  (timebase reset) is never fresh — its age cannot be
  known, so it is never driven. Half a second bridges
  brief camera dropouts at 72–90 Hz without freezing;
  a starting value to tune on-device, like the smoothing
  alpha.
- `FaceSampler.expireStale(nowNs)`: drops the standing
  face and the smoothing state together (recovery seeds
  from the new frame alone, never blends a minutes-old
  face), counted in `facesExpired`, never as a sample
  failure. A brief dropout inside the window keeps the
  previous face exactly as before.
- FrameLoop step 6c: on a failed sample, expiry runs
  before the avatar drive (6d) and the capture indicator
  (6e), dropping the loop's `lastFace` mirror with the
  sampler's face and counting `framesFaceExpired`. The
  avatar returns to neutral and the indicator goes dark
  the frame the window closes.

Shell-owned only; no trunk change, so no SEAM entry is
owed. No wire change, no new capture: expiry only ever
removes face data sooner, in the same privacy family as
the toggles (docs/EYE-TRACKING.md).

## Verification

Harness section 892, 10 checks
(tools/ProbeHarnessFaceFrameExpiry.kt): window value,
fresh at sample time and boundary, stale past it,
future-stamped never fresh, expiry no-op with no face,
brief dropout keeps the face, lost face expires without
counting as a sample failure, recovery seeds fresh
(jaw 1.0, not the 0.5 blend), and the frame-loop wiring
order (expire before drive and indicator, mirror dropped
with the sampler face). `verify.sh` list updated (the
harness file joins the compile line).

## Still owed

First run on a Quest Pro: whether 500 ms is the right
window (dropout bridging vs frozen-face hang) is a
device-tuning fact. Layer 2 / face social cues remain
blocked on the base surface; HOME/reload and Asset
Blacklist only if Joe wants them.

## Landing

Step landed Dec 25, 2026: remote
e48dc4f5e9ec13fa226995930f614663e9047148, tree
933ac8a29c413a6ab7ea2fef6ca10cd02f34d3c6 verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: whole `verify.sh` run — section 892 PASS
(all 10), one unrelated known flake ("connect falls
back to GetMesh when GetMesh2 is absent", recorded
in STATE.md since Dec 10); harness rerun from the
compiled classes PASS 9436 / FAIL 0; Android compile
stage standalone from the same script lines passed
(ANDROID_STAGE_OK); native 127 expected (NDK gone).
UNVERIFIED-ON-DEVICE.
