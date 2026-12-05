# M5 face-tracking evaluation, part 5 — the persistent in-world capture indicator (landed Dec 5, 2026)

The fifth M5 chunk: the wearer can now see, at a glance, what is
capturing them while they are in-world — after login, when the
login panel (and its capture view) is gone. Until this step the
capture state was glanceable only while the panel was up (the
capture view + the Enter VR status message, docs/M5-CAPTURE-TOGGLE.md);
in-world the wearer had no live indicator. Everything remains
UNVERIFIED-ON-DEVICE until a real Quest (Pro, for the eye/face
paths) runs it.

## What it is

Two small dots, head-locked in the lower-right of the view:

| Dot | Colour | Means |
|---|---|---|
| Eye | teal (the laser's colour) | Gaze is driving the avatar's eye bones right now |
| Face | amber | Face weights are driving the avatar's facial bones right now |

A dot shows only for a source that is actually live this frame.
No dots means nothing is capturing — the indicator never implies
a source is live when it is not, and it never shows a source the
headset does not have (the toggles already force those off —
docs/M5-CAPTURE-TOGGLE.md). The dots are 12 mm squares, 0.9 m in
front of the head, 0.30 m right and 0.22 m down of the forward
axis, the face dot 0.03 m right of the eye dot — small enough to
ignore, bright enough to notice when they appear or vanish.

## The model — `quest/xr/CaptureIndicator.kt`

Pure Kotlin, no Android imports. `planCaptureIndicator(headPosition,
headOrientation, eyeLive, faceLive)` returns the plan for one
frame — the dots in eye-then-face order — or null for a malformed
head pose (wrong array sizes, a non-finite entry), never a throw,
because the frame loop must never die on a bad pose. An empty plan
(no live source) is a real plan, not a null: the scene clears the
dots, and the status line can still say "Capture off".

Placement is head-locked, like the login panel
(`placePanelInFrontOfHead`): the dots sit at head + forward × 0.9
+ right × 0.30 − up × 0.22, and their rotation IS the head
orientation, so each dot's +Z faces the wearer and the flat square
reads unmirrored. A dot is a flat square facing the wearer — the
unit cube scaled (12 mm, 12 mm, 3 mm), thin along the head's
forward axis. `CaptureIndicatorPlan.describe()` is the one-line
summary ("Eye live · Face live" / "Capture off").

## What counts as live

The frame loop computes the plan after the drive (new step 6e),
from this frame's located head pose:

- **Eye live** = the eye-bones toggle is effectively on AND the
  solved frame carries a real gaze. A dropped gaze is head-gaze,
  never live — so a Quest 2/3/3S (no eye cameras), a refused OS
  permission, or an eye toggle flipped off all read as no eye dot,
  honestly.
- **Face live** = the face toggle is effectively on AND a face
  frame stands. A face toggle flipped off drops the in-flight
  face the same frame (step 6c), so the face dot vanishes with it.

The plan is mirrored even on a frame the driver then skips, so the
dots never flicker on a skipped frame; on a frame the runtime asks
not to render, the previous plan stands. The LookAt toggle has no
dot: LookAt is grid egress, not a local drive, and its half still
waits on the base surface (docs/M3-EGRESS-LAYER1.md) — a dot for
it would imply a live output that does not exist yet.

## The draw — `SyncedWorldScene`

Two fixed slots, one per dot, sharing the proxy's unit cube with
their own appearance (`INDICATOR_EYE_APPEARANCE` teal,
`INDICATOR_FACE_APPEARANCE` amber, in `WorldSync.kt` — distinct
colours so the two sources read apart at a glance). The eye slot
always wears the eye appearance, the face slot the face
appearance, so a dot never needs a material swap; a dot that is
not live this frame has its entity removed. `updateCaptureIndicator`
runs in `updateAvatar` right after the laser, before anything that
can early-return — the dots matter in-world after login, when
there may be no driven pose yet, and they must never flicker on a
frame the avatar update skips. Both entities are destroyed with
the scene. `captureIndicatorDrawn` (0, 1, or 2) is the scene's
count.

The activity gates the provider on login (`viewerSession != null`):
the dots only draw in-world after the panel hides — the panel
shows the capture state while it is up. The flat status line
names the same state (`indicatorLine` in the loop line — " —
capture: Eye live · Face live" while a source is live, nothing
when none is).

## Verification (host — no runtime, no headset)

- ProbeHarness section 44 (13 checks): the plan is null on a
  malformed head pose; empty when nothing is live (describes
  "Capture off"); one EYE dot / one FACE dot / two dots eye first;
  the eye dot sits 0.9 m ahead, 0.30 m right, 0.22 m down of the
  head at identity, facing the wearer at 12 mm; the face dot sits
  0.03 m right of the eye dot; the dots follow a head turned 90°
  (same offsets in head space); describe names the live sources;
  the frame loop mirrors both dots after a frame with gaze + face
  live, only the eye dot with no face sampler, only the face dot
  when the gaze is invalid (head-gaze is never live), empties the
  plan the same frame the toggles flip off (and restores it on
  re-enable), and plans an empty indicator (never null) with no
  capture sampler; the appearances are distinct, teal eye / amber
  face.
- Android compile clean + NDK compile clean (real + stub).

## Honest gaps (owed, not hidden)

- **The default is still Joe's call.** All off is the proposal
  (SCOPE.md open question #1); until he rules, the viewer ships
  opt-in, and the dots only ever appear after the wearer opts in.
- **No LookAt dot.** The LookAt half of Layer 1 egress is still
  blocked on the base gaze→LookAt surface (linkpoint-base remote
  main unchanged at `f251ca87`); when it lands, the indicator
  gains a third dot — or the eye dot gains a LookAt meaning —
  only once the output is real.
- **The native sample still polls the eye-gaze action** as part
  of the shared per-frame call when the eye toggle is off — the
  gaze is dropped in the solver before it becomes a pose, but a
  native-side skip of the action is owed.
- **Social (the other half of M5) is not started.** Presence,
  nameplates and the face-driven social cues in-world are separate
  chunks after the capture pipeline proves out.
- **Nothing here has seen a live signal.** All of the above is
  host-verified against canned wires and fakes.
  UNVERIFIED-ON-DEVICE until a real Quest (Pro, for the eye/face
  paths) runs it.
