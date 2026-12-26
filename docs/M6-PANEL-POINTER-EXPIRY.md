# M6 step 840 — a frozen panel pointer expires when the capture feed dies

UNVERIFIED-ON-DEVICE.

## Survey

Continuing steps 838/839's audit of the capture feed for
state that stands forever when sampling stops. The posed
AgentUpdate refuses a stale pose (2 s), touch intent has
its freshness window, the face expires at 500 ms, and the
object drag now expires too. The panel pointer had no
equivalent:

`PanelPointer` only steps on a solved capture frame (the
sampler steps it inside `sampleFrame`, and the frame loop
mirrors `capture.lastPointer` only on success). If the
capture sample then fails for good — native error,
tracking lost — the pointer never steps again: the last
hover and laser stand forever. The world scene keeps
drawing the frozen beam, the panel pixels keep the hover
highlight lit, and the status line keeps naming a hover
nobody sampled. `idle()` already clears the state when
the panel hides, but nothing covered the feed itself
going away while the panel stays up.

Audit notes on the other candidates: locomotion intent
is already freshness-gated at egress (`Locomotion.isFresh`
in RegionConnect; a stale intent sends zero flags and
keeps only its accumulated yaw offset), the capture
indicator is re-planned every frame from this frame's
solved frame (eye-live already goes dark on a failed
sample, face-live with step 838), and typing presence
already expires. The driven local-avatar pose still
stands on a dead feed — that is the next candidate, not
this step.

## What landed

- `PANEL_POINTER_MAX_SAMPLE_GAP_NS` = 500 ms
  (PanelPointer.kt), matching the face frame's and the
  object drag's windows: brief dropouts at 72–90 Hz keep
  the pointer exactly as before; a lost feed does not. A
  starting value to tune on-device.
- `PanelPointer.expireStale(nowNs)`: past the window (or
  on a clock that ran backwards, when the state's age
  cannot be known) the standing state clears, counted in
  `statesExpired`. The click record and the trigger edges
  stand, so a trigger still held when sampling resumes
  does not re-click, exactly as after `idle()`; releasing
  and pressing again clicks fresh. Every `step()`
  refreshes the window; an idle pointer (panel hidden,
  no state standing) never expires.
- `CaptureSampler.expireStalePointer(nowNs)`: expires the
  pointer and drops the sampler's `lastPointer` mirror
  with it, so no consumer can read the stale state back.
- FrameLoop step 6b3: on a failed capture sample the
  expiry runs with the frame's predicted display time,
  beside the object-drag expiry; `framesPanelPointerExpired`
  counts it and the `lastPanelPointer` mirror clears, so
  the scene laser, the panel hover highlight and the
  status line all stop claiming the point together.

Shell-owned only; no trunk change, so no SEAM entry is
owed. No new wire: nothing is sent, the pointer simply
stops claiming a point the feed no longer reports.

## Verification

Harness section 894, 10 checks
(tools/ProbeHarnessPanelPointerExpiry.kt): window value,
brief dropout keeps the hover at the boundary, lost feed
clears hover and laser with the click record standing,
expiry before any step is a no-op, backwards clock
expires, a fresh step refreshes the window, a still-held
trigger does not re-click after expiry (release + press
does), an idle pointer is never expired, the sampler
drops its mirror with the state, and the frame-loop
wiring (expiry on a failed sample, counted, mirror
cleared). `verify.sh` list updated (the harness file
joins the compile line).

## Still owed

First run on a Quest: whether 500 ms is the right window
(dropout bridging vs a laser hanging on a dead feed) is
a device-tuning fact, like the face and drag windows.
The driven local-avatar pose standing on a dead feed is
the next stale-state candidate. Layer 2 / face social
cues remain blocked on the linkpoint-base gaze→LookAt
surface.

## Landing

Step landed Dec 25, 2026: remote
7e8c3c5cb94258ba0a12322f44df4cf3c3b7c63f, tree
814d6c81ebb82960fdd357a97fb1a7e891b71f2a verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: whole `verify.sh` run — section 894 PASS
(all 10), one unrelated timing flake ("kick
mid-handshake fails the connect with the reason");
harness reruns from the compiled classes PASS 9455 /
FAIL 1 each, a different unrelated timing flake each
time (kick mid-handshake, then the GetMesh fallback
recorded since Dec 10); Android compile stage
standalone from the same script lines passed
(ANDROID_STAGE_OK); native 127 expected (NDK gone).
UNVERIFIED-ON-DEVICE.
