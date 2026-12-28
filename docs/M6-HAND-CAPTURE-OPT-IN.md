# M6 step 912 — hand-tracking capture opt-in

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 911 gave the eye/face rows an OS permission prompt and
deliberately left hand tracking out: it had no capture row.
Surveying the hand path showed the gap was wider than the
prompt:

- The manifest declares `com.oculus.permission.HAND_TRACKING`
  and the attach probe resolves `handTracking` as
  PRESENT / ABSENT / PERMISSION_DENIED like every source, but
  nothing ever requested the permission — a fresh install
  stayed denied, with no in-viewer surface naming it.
- Worse, hand capture had **no in-viewer toggle at all**:
  `CaptureToggles` covered eye bones / LookAt / face only, and
  the sampler consumed tracked hands unconditionally whenever
  the native sample carried them. Grant the permission in
  Horizon OS settings and hand capture was simply always on.
  That contradicts docs/TRACKING.md privacy rule 1 — opt-in
  twice over (OS permission AND in-viewer toggle, default
  off) for each capture class; either one off = no capture.
- Default-off is safe here: tracked hands only drive the
  avatar's wrist target and finger bones, and both have the
  controller fallback (grip wrist + trigger/grip curl,
  IK_SOLVED, never presented as tracked). Locomotion and the
  panel pointer ride the Touch controllers, not hand joints.
  So the honest shape is a real toggle, not a permission-only
  status row.

## Change

- `CaptureToggles.hand` (default off, `capture.hand` pref,
  missing key = off): `effective()` needs handTracking
  PRESENT, so absent/denied forces it off whatever was
  stored. `ALL_ON` (the no-policy path) includes it.
- Capture view gains a HANDS row ("MY HANDS MOVE MY AVATAR")
  between FACE and CALIBRATE; the four toggle rows +
  calibrate compress into the band the three rows +
  calibrate held, DONE/status unmoved. The row shows
  ON / OFF / NO HEADSET / NO PERMISSION like the others.
- The step-911 permission model now maps HAND →
  `HAND_TRACKING_PERMISSION`: tapping the denied row fires
  the OS prompt, a grant settles PRESENT
  (`noteCapturePermissionGranted(item)`, now item-based) and
  applies the tap, a refusal/cancel changes nothing.
  ABSENT never prompts. Body tracking stays unrequested
  (install-time permission).
- The toggle gates capture itself, same frame: the frame
  loop passes `captureHands = toggles.hand` (effective), the
  native sample skips `xrLocateHandJointsEXT` entirely when
  off (the eye-gaze-skip pattern — no hand data read from
  the runtime, fields arrive invalid), and the solver drops
  tracked hands for wrist target + finger pose as
  defence-in-depth, falling back to the controller paths.
  Hand data is never logged or reported; the toggle is one
  boolean, safe to persist and print.

Shell-owned. No SEAM divergence, no wire change. Never
faked: off/absent/denied hands are controller curl or
nothing, flagged as what they are.

## Verification

Harness section 966
(`tools/ProbeHarnessHandCaptureOptIn.kt`, 10 checks):
permission mapping + only-denied prompts, default off +
prefs, effective needs PRESENT, toggle refusal, row
layout, activity/session wiring, sampler + native gates.
Whole verify.sh: run 1 three FAIL (two capture-render
pixel pins at the old row geometry, one pref-count pin);
run 2 section 966 all 10 PASS, 10173 PASS, no FAIL,
harness + Android compile passed (reached native),
native 127 expected (NDK gone), so the C++ gate is
source-reviewed only. UNVERIFIED-ON-DEVICE.

## Landing

Landed Dec 27, 2026 as remote
ffb186f6703749dc2c3891eaad85183f55fab2e2
(tree 9bea06daaa76331b7d58b7e189b148029277d25b, verified
local=remote). Harness total 10173 checks.
UNVERIFIED-ON-DEVICE.

## First Quest run

Fresh install, enter VR, open CAPTURE: HANDS reads
NO PERMISSION; tap it — the Horizon OS prompt appears;
allow — the row turns ON and tracked fingers/wrists drive
the avatar. Tap again — OFF, and the avatar falls back to
controller curl the same frame. Deny instead — status
points at Horizon OS settings, row stays off. Confirm the
compressed rows stay readable and tappable, and that a
late grant delivers hand joints without re-entering VR
(the hand trackers are created at capture create).
