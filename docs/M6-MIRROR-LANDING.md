# M6 step 867 — the frame-loop mirrors belong to their login

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire.

## Survey

Step 866's candidate: the frame-loop mirrors across a
re-login — `lastObjectHighlight`, `lastObjectTouchLaser`,
`lastCaptureIndicator`, `lastDriven` — plus the scene's
`ownPlate` and the `avatarMeshFailed` latch, for old-login
state judging neither identity nor generation.

Exit VR already stands whole: the loop is stopped and
nulled and the renderer (with the scene) destroyed, so a
re-entry builds every mirror fresh. Inside one VR session,
across logout / re-login:

- **`lastDriven` stands untouched.** It is the wearer's
  own body pose, replanned from each fresh capture sample
  and expired past the sample-gap window (step 841). The
  scene draws the local body before login by design, and
  its appearance inputs (worn mesh, baked textures) are
  per-frame providers reading the standing login, so the
  pose carries no old-login identity. The harness now
  pins the expiry + provider shape.
- **Highlight + touch laser mostly clear, with a gap.**
  The drag step clears both mirrors on a null snapshot, a
  panel up, or no placement — but only on a frame with a
  fresh capture sample. On a failed sample they stand
  inside the drag's 500 ms dropout window by design, and
  their scene providers, unlike the capture indicator's,
  judged no session at all: a logout inside that window
  drew the old login's outline and beam over the
  logged-out sky until the expiry landed.
- **The capture indicator could claim a capture that
  ended.** The plan replans every iteration, but a
  malformed head pose plans nothing and the previous plan
  stood — including after both toggles flipped off, when
  the dots and the flat status line kept claiming
  eye/face live. The privacy rule is that off stops the
  claim the same frame.
- **`ownPlate` replans, but the merge judged nothing.**
  The plate is replanned from the current providers every
  frame (own id null while logged out plans no plate),
  yet `updateNameplates` merged whatever plate stood
  without judging it against the standing login — a plate
  left standing by a frame that never replanned it would
  draw over the new login's avatar.
- **`avatarMeshFailed` latched for the whole VR
  session.** Its comment called the failure deterministic
  for the session, but the mesh update's inputs are the
  login's — baked textures, hidden faces, worn state. A
  failure the old login's textures caused kept every
  later login on the pose proxy until Exit VR.

## Fix

- The highlight and touch-laser scene providers read
  only under a standing `viewerSession`, the capture
  indicator's existing gate. The panel laser stands
  pre-login — pointing at the login form needs it.
- The indicator mirror clears to the empty plan the
  frame neither source is live, malformed pose or not.
  A malformed pose with a source still live keeps the
  previous plan, so the dots never flicker.
- The own-plate merge judges the plate's agent id
  against the standing login's own id.
- The mesh-failure latch clears on the two login
  identity switches step 866 established — snapshot
  provider and texture fetcher — one retry per switch,
  re-latching if the failure is truly deterministic.
  The fetcher switch retries the same frame on the new
  login's textures; the provider switch retries the
  next frame.

## Harness

Section 921, 10 checks (source-shape, the established
style): doc referenced, highlight provider gated, touch
laser gated with panel laser standing, indicator clears
when nothing live, malformed-pose flicker guard stands,
own plate judged at merge, mesh latch clears on both
identity switches, latch still latches on failure,
`lastDriven` expiry + provider stand, Exit VR teardown
stands.

## First Quest run

In VR, hover an object, then log out inside a capture
dropout (or re-login as a different account): no old
outline or beam draws over the sky or the new region.
Flip both capture toggles off: the dots and the status
claim stop the same frame. Re-login as a different
account: the own plate never carries the old name, and
a body that fell back to the proxy under the old login
retries the skinned mesh under the new one.

## Landing

Remote `216d16cc0fc7f4bb95419dd8f6374cdd62cf5bf2`
(tree `97cdd9fcc37a44a1802bb09ac784f12f21df8bf7`,
verified local = remote; gate OK, 422 standing,
patch 200, head re-read separately after the patch).
Harness section 921, 10 checks, 9725 total; whole
verify.sh passed harness + Android compile, native
127 expected (NDK gone). Two earlier verify attempts
OOM-killed in the harness compile under concurrent
loops; the third, after memory freed, passed whole.
