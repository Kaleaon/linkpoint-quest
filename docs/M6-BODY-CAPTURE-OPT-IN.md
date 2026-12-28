# M6 step 914 — body-tracking capture opt-in + indicator

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 913's candidate: body tracking had the same always-on
question hands had before step 912. Surveying the code
confirmed body tracking is genuinely captured, not just
probed:

- The manifest declares
  `com.oculus.permission.BODY_TRACKING` (install-time) and
  the attach probe resolves `bodyTracking` as
  PRESENT / ABSENT / PERMISSION_DENIED like every source.
- The native sampler calls `xrLocateBodyJointsFB`
  unconditionally whenever the body tracker was created,
  and the solver let valid FB joints override the torso
  estimator (pelvis/torso/chest/neck/head/collars, plus
  body-tracked arms), flagged TRACKED.
- But `CaptureToggles` covered eye bones / LookAt / face /
  hand only: no BODY row, no toggle, no indicator dot.
  Install the app on a body-tracking headset and body
  capture was simply always on — against docs/TRACKING.md
  privacy rule 1 (opt-in twice: OS permission AND
  in-viewer toggle, default off) and its visible-state
  rule.
- Default-off is safe: with body off the torso estimator
  stands (ESTIMATED, never faked as tracked), arms fall
  back to IK from hand/controller wrist targets, and
  stance legs were already estimated (the FB set has no
  legs). So the honest shape is a real toggle, like
  hands in step 912 — not a status-only row.

## Change

- `CaptureToggles.body` (default off, `capture.body`
  pref, missing key = off): `effective()` needs
  bodyTracking PRESENT. `ALL_ON` includes it;
  `describe()` gains "Body on/off".
- Capture view gains a BODY row ("MY BODY MOVES MY
  AVATAR") between HANDS and CALIBRATE; the five toggle
  rows compress to 40px at 512 (4px gaps) so
  CALIBRATE/DONE/status never move. The row shows
  ON / OFF / NO HEADSET / NO PERMISSION like the others,
  and a refused tap names the body capability (not the
  eye capability the refusal helper defaulted to).
- The permission stays install-time and unrequested: the
  step-911 model maps BODY to no runtime permission, so
  a denied row points at Horizon OS settings instead of
  firing a prompt that cannot appear.
- The toggle gates capture itself, same frame: the frame
  loop passes `captureBody = toggles.body` (effective),
  the native sample skips `xrLocateBodyJointsFB`
  entirely when off (the eye/hand skip pattern — no body
  data read from the runtime, fields arrive invalid),
  and the solver's `bodyJoint` returns null as
  defence-in-depth, so the estimator stands.
- Indicator: violet BODY dot in a fixed fourth slot
  (eye anchor, face +0.03 m, hand +0.06 m, body
  +0.09 m), live only when the body toggle is on AND a
  solved torso-chain joint (pelvis/torso/chest/neck/
  collars) is TRACKED — the estimator writes ESTIMATED
  there, and HEAD is excluded because the estimator's
  head is TRACKED from the head pose alone.
  `describe()` gains "Body live"; scene fourth slot,
  drawn count 0–4. Body data is never logged or
  reported; the toggle is one boolean.

Shell-owned. No SEAM divergence, no wire change. Never
faked: off/absent/denied body is the estimated torso,
flagged as what it is.

## Verification

Harness section 968
(`tools/ProbeHarnessBodyCaptureOptIn.kt`, 10 checks):
no runtime permission for BODY, default off + prefs,
effective needs PRESENT, toggle refusal, row layout,
activity wiring, sampler + native gates, indicator
slot/describe, body-live provenance rule, frame-loop +
scene wiring. Whole verify.sh: section 968 all 10 PASS,
harness + Android compile passed (reached native),
native 127 expected (NDK gone). UNVERIFIED-ON-DEVICE.

## Landing

Landed Dec 27, 2026 as remote
f41b16bdcb2e0f1565ca94bec3c8a33e367608b2
(tree a250f3a633d956dba706434053e6609234616540, verified
local=remote). Harness total 10193 checks.
UNVERIFIED-ON-DEVICE.

## First Quest run

On a body-tracking headset, enter VR, open CAPTURE:
BODY reads OFF (fresh install) — tap it ON and the
tracked torso/arms drive the avatar, violet dot fourth
in the indicator row. Tap OFF — estimated torso the
same frame, dot out. On a headset without body
tracking the row reads NO HEADSET and never prompts;
denied reads NO PERMISSION and points at Horizon OS
settings. Confirm the five compressed rows stay
readable and tappable.
