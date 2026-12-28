# M6 step 911 — capture permission request

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 903–910 closed the manifest / identity declarations.
Re-surveying first-run blockers found the runtime half of
the capture permissions missing: the manifest declares
`com.oculus.permission.EYE_TRACKING` /
`FACE_TRACKING` / `HAND_TRACKING` and the attach probe
reads them with `checkSelfPermission`, but nothing in the
shell ever called `requestPermissions`. On a fresh install
eye and face therefore resolve PERMISSION_DENIED forever,
and the capture view's only answer was "ENABLE IT IN
HORIZON OS SETTINGS" — the wearer had to leave VR, find
the app's permission page, and grant by hand before the
founding eye-tracking feature could ever turn on.

## Change

- New pure `xr/CapturePermissionRequest.kt`:
  `capturePermissionFor` (eye rows → EYE_TRACKING, face
  row → FACE_TRACKING, CALIBRATE/DONE → null),
  `shouldRequestCapturePermission` (only PERMISSION_DENIED
  prompts — ABSENT has no cameras to grant, PRESENT needs
  none), `capabilityAfterCapturePermission` (a grant
  settles PRESENT, since PERMISSION_DENIED already proved
  hardware + extension at attach; anything else is
  untouched), and the request code.
- The capture click's refusal branch now delegates to
  `refuseCaptureToggle` (shrinking `onPanelClick`, which
  is at the JVM method limit): a denied eye/face row
  remembers the tapped row, shows "ALLOW IT IN THE
  HORIZON OS PROMPT", and fires `requestPermissions` for
  exactly that source. No prompt at startup, none for a
  source the headset lacks — the tap is the opt-in.
- `onRequestPermissionsResult`: a grant updates
  `session.captureCapabilities` to PRESENT and applies
  the tap that asked (toggle flips + persists, status
  names it); a refusal or cancelled prompt (empty
  `grantResults`) changes nothing and points at Horizon
  OS settings. The pending row clears on every result.
- Hand tracking deliberately not requested here: it has
  no capture row / opt-in surface, so its prompt is its
  own step, not a ride-along. Body tracking is
  install-time per Meta's doc, already granted.

Shell-owned. No SEAM divergence, no wire change. Privacy
unchanged: OS permission + in-viewer toggle both still
gate capture; the prompt only makes the first reachable.

## Verification

Harness section 965
(`tools/ProbeHarnessCapturePermissionRequest.kt`, 10
checks): doc referenced; permission mapping per row;
only denied prompts; grant settles PRESENT; refusal and
non-denied states untouched; activity fires
`requestPermissions` once with the pinned code; result
handler clears pending + applies the tap; cancelled
prompt is a refusal; no startup request; hand/body not
requested. Whole verify.sh: run 1 section 965 nine PASS,
one pin miscounted (super call); run 2 section 965 all
10 PASS, Android compile caught the private
captureCapabilities setter (session method added); run 3
10163 PASS, no FAIL, harness + Android compile passed
(reached native), native 127 expected (NDK gone).

## Landing

Landed Dec 27, 2026 as remote
0c89dcd6e0dc0508259269f59cfe706291106dcc
(tree 28d969bf237fa98f87d891913dbb65b2c28bff05, verified
local=remote). Harness total 10163 checks.
UNVERIFIED-ON-DEVICE.

## First Quest run

Fresh install on a Quest Pro, enter VR, open CAPTURE, tap
EYE BONES: the Horizon OS prompt appears; allow it — the
row turns ON without leaving the view. Tap FACE, deny —
status points at Horizon OS settings, row stays off. On
Quest 3 the eye/face rows read NOT AVAILABLE and never
prompt. Also confirm the face tracker created at Enter VR
starts delivering after a late grant, or note that it
needs a re-enter.
