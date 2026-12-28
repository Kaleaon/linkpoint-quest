# M6 step 913 — hands-live capture indicator dot

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 912 gave hand capture its opt-in toggle (default off,
OS permission + in-viewer toggle), closing the always-on
gap. But the persistent in-world capture indicator
(docs/M5-CAPTURE-INDICATOR.md) still had eye/face dots
only: with HANDS on and tracked fingers driving the
avatar, the wearer had no glanceable live signal in-world
— the flat status line and the capture view were the only
places naming it, and neither is visible while immersed
after login. TRACKING.md's visible-state rule wants the
live state glanceable for every capture class.

## Change

- `CaptureIndicatorKind.HAND` + `planCaptureIndicator(...,
  handLive)` (default false, so existing callers and plans
  stand unchanged). Dots stay in fixed slots — eye anchor,
  face one gap (0.03 m) right, hand two gaps right — so a
  dot never moves when another source drops. `describe()`
  gains "Hands live", which also carries it to the flat
  status line's capture segment.
- `handCaptureLive(frame, handToggleOn)` (pure, in
  `CaptureIndicator.kt`): live only when the hand toggle
  is effectively on AND at least one solved hand carries
  TRACKED finger bones. Controller-curl hands are
  IK_SOLVED and never count — the dot must not claim hand
  capture while the avatar's fingers are a template; a
  null frame is never live. One tracked hand is enough
  (the toggle is one switch for both hands).
- Frame loop step 6e computes `handLive` beside eye/face
  and includes it in the nothing-live clear, so flipping
  HANDS off clears the dot the same frame, malformed head
  pose or not (the step-867 rule).
- Scene: third fixed slot (`indicatorHandEntity`),
  `INDICATOR_HAND_APPEARANCE` green, distinct from teal
  eye / amber face at a glance; `captureIndicatorDrawn`
  counts 0–3; teardown clears all three.

Shell-owned. No SEAM divergence, no wire change, no new
capture: this only reports state the solver already has.
Hand data is never logged — the dot is one boolean.

## Verification

Harness section 967
(`tools/ProbeHarnessHandCaptureIndicator.kt`, 10 checks):
doc, hand-only plan + describe, all-live order, fixed
third slot, default-off compatibility, tracked live,
controller-curl/estimated/absent never live, toggle-off /
no-frame never live, frame-loop wiring, scene slot +
distinct colour. Whole verify.sh: run 1 section 967 all
10 PASS, six stale indicator pins (frame-loop dot counts,
rig placement, mirror-landing string) plus one timing
flake; run 2 harness + Android compile passed (reached
native), native 127 expected (NDK gone).

## Landing

Landed Dec 27, 2026 as remote
fa8a71882128fbe67c79ca5631ff5749481a6ed6
(tree c2d7c6be174ea5afc29e3b9d1537ebccc40e7844, verified
local=remote). Harness total 10183 checks.
UNVERIFIED-ON-DEVICE.

## First Quest run

Log in with HANDS on (CAPTURE view): a green dot appears
right of where the eye/face dots sit while tracked hands
drive the avatar; put the controllers down / cover the
hands so tracking drops to controller curl — the dot
goes out. Flip HANDS off in the capture view — no dot
after login. Eye/face dots unchanged in place and colour.
