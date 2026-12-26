# M6 step 839 — a held grab expires when the capture feed dies

UNVERIFIED-ON-DEVICE.

## Survey

Continuing step 838's audit of the capture feed for state
that stands forever when sampling stops. The posed
AgentUpdate refuses a stale pose (2 s), touch intent has
its freshness window, and the face now expires at 500 ms.
The object drag had no equivalent — and its failure mode
is worse than a frozen local pose, because it holds state
on the simulator:

`FrameLoop` step 6b3 only steps `ObjectDrag` on a solved
capture frame (`solvedThisFrame != null`). If the capture
sample then fails for good — native error, tracking lost —
the drag never steps again: a held grab's trigger release
can never be seen, no `ObjectDeGrab` is ever sent, the
script's touch stays held, and the laser + touch highlight
freeze on the held object. `idle()` already releases when
a panel opens or the world goes away, but nothing covered
the feed itself going away.

## What landed

- `OBJECT_DRAG_MAX_SAMPLE_GAP_NS` = 500 ms
  (VrObjectDrag.kt), matching the face frame's window:
  brief dropouts at 72–90 Hz keep the hold exactly as
  before; a lost feed does not. A starting value to tune
  on-device.
- `ObjectDrag.expireStale(nowNs)`: past the window (or on
  a clock that ran backwards, when the state's age cannot
  be known) a held grab releases as `cancelled = true` —
  the same release shape `idle()` sends, so the activity
  delivers it and the sim gets its ObjectDeGrab — counted
  in `holdsExpired`; a hover-only state simply clears.
  The trigger edges stand, so a trigger still held when
  sampling resumes does not re-grab, exactly as after
  `idle()`; releasing and pressing again grabs fresh.
  Every `step()`/`idle()` refreshes the window.
- FrameLoop step 6b3: on a failed capture sample the
  expiry runs with the frame's predicted display time,
  the release is delivered through the standing
  `deliverDragRelease` path, `framesObjectDragExpired`
  counts it, and the drag / laser / highlight mirrors
  clear with the state.

Shell-owned only; no trunk change, so no SEAM entry is
owed. No new wire: the expiry sends the ObjectDeGrab the
release would have sent, only sooner than never.

## Verification

Harness section 893, 10 checks
(tools/ProbeHarnessObjectDragExpiry.kt): window value,
brief dropout keeps the hold at the boundary, lost feed
releases cancelled with counters, expiry before any step
is a no-op, hover-only state clears with no release,
backwards clock expires, a fresh step refreshes the
window, a still-held trigger does not re-grab after
expiry (release + press does), an idle release is never
expired twice, and the frame-loop wiring (expiry on a
failed sample, delivered, counted). `verify.sh` list
updated (the harness file joins the compile line).

## Still owed

First run on a Quest: whether 500 ms is the right window
(dropout bridging vs a grab hanging on a dead feed) is a
device-tuning fact, like the face window. Layer 2 / face
social cues remain blocked on the linkpoint-base
gaze→LookAt surface.

## Landing

Step landed Dec 25, 2026: remote
4f4a4e44a7370146fddc43133e72bb8ec07008c8, tree
5414d589931f20a6ebc6a30527e343ccfea04aae verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: whole `verify.sh` run — section 893 PASS
(all 10), one unrelated timing flake ("connect auto
re-enters on a region crossing"); harness rerun from
the compiled classes PASS 9446 / FAIL 0; Android
compile stage standalone from the same script lines
passed (ANDROID_STAGE_OK); native 127 expected (NDK
gone). UNVERIFIED-ON-DEVICE.
