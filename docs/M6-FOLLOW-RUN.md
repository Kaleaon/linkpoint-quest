# M6, step 125 — follow FAST_AT run tuning (Dec 8, 2026)

Landed Dec 8, 2026 (remote bd3072f26f8640de88f054560f537c1a00477176). Still UNVERIFIED-ON-DEVICE: nothing here has run on a Quest.

Step 124 named the gap in docs/M6-FOLLOW.md "What is NOT
here": "Running after a resident: walk only (AT_POS). FAST_AT
is a later tuning chunk." This step closes it. A resident
walking away at walk speed never gets caught by a walker —
the follow trailed them at a fixed distance forever. Now the
follow runs when the target is far and walks when close.

## What landed

- The model (`VrFollow.kt`): `FOLLOW_RUN_M = 10f` — past
  this horizontal distance the follow runs; `FOLLOW_RUN_CONTROL_FLAGS = AT_POS or FAST_AT`
  (the walk flags stay `FOLLOW_CONTROL_FLAGS = AT_POS`);
  `followControlFor` gains a `running` flag (default
  false) that picks the run flags; `followTick` runs when
  `distance > FOLLOW_RUN_M` and walks otherwise, carrying
  the gait on `FollowTick.running` (false while waiting,
  arrived, or lost); `followLine` gains a `running` flag
  and reads " — Following <name> (running)" while running
  — waiting wins over running, since a waiting tick
  carries no control at all. Pure Kotlin, no Android
  imports, no new wire — so no SEAM entry is owed.
- The boundary is strict: exactly 10 m walks, just past
  10 m runs. Inside 10 m the approach to the 2 m arrive
  circle stays smooth instead of overshooting and
  oscillating; past it the avatar runs at roughly twice
  walk speed, closing a walking target's lead. 10 m is a
  starting value to tune on-device, like the M5 rotation
  signs. Arrival is unchanged — a far target that walks
  into the 2 m circle still arrives and stands still, and
  an ARRIVED follow that watches its target walk past
  10 m resumes running.
- The frame loop (`QuestVrActivity.kt`): `followRunning`
  rides with `followWaiting` — set from `tick.running`
  in `onFollowTick`, cleared on the idle early-return and
  on every follow reset (toggle stop / start, Exit-VR
  teardown, fresh login, region change, cross-region
  teleport arrival), and carried into the flat line
  (`followLine(followState, followWaiting, followRunning)`),
  so the wearer sees the gait change on the status line.
  The locomotion source needed no change: it already ORs
  `follow.controlFlags` into the base intent, so FAST_AT
  rides the same path AT_POS did. The scene's yaw-offset
  provider and the rig placement are untouched — running
  changes the gait, not the steering.

## What is NOT here

- LOST auto-retry: a lost follow is terminal until the
  wearer taps FOLLOW again.
- Follow from the radar row or the profile: the button
  lives on the thread view only — both other rows are
  full, and the flow (radar row → thread → FOLLOW)
  mirrors PROFILE.
- The wearer's own nameplate showing the active group:
  weak — our own plate is not drawn.
- The -2 preset discrepancy: live-grid check only.
- M3 Layer 2 / face-driven social cues: still blocked on
  the base gaze→LookAt surface (the base seed diverged
  from linkpoint-base remote main; the sync belongs to
  the base workstream).

## Verification

ProbeHarness section 179 (6 checks, harness 2522 total):
the tick running past ten metres (AT_POS or FAST_AT,
`running` true, yaw offset still exact) and walking
inside it (AT_POS only); walking at exactly ten metres
and running just past it; `followControlFor` carrying
FAST_AT only when running; resuming from ARRIVED running
when the target is far again; still standing still on
arrival and waiting without a pose while far (both with
`running` false); the line naming the run and waiting
still winning over running. Section 178's walk-flags
check was updated to the new shape (walk flags AT_POS
only, run flags add FAST_AT, `FOLLOW_RUN_M` 10 m) —
its pinned behaviour changed with this step, so the
check changed with it; all other section-178 checks
pass unchanged (their 10 m fixtures sit exactly on the
walk side of the boundary). The Android compile + NDK
compile + host probes + M2 verify ride `verify.sh`,
as usual — "M2 verify OK", full log (stdout + stderr)
docs/verify-2026-12-08-m6-follow-run.log. First run on a
Quest still owed.
