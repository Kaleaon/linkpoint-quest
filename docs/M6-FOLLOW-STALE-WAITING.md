# M6 step 844 — a stale autopilot target expires even while waiting

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire: nothing is sent, the
autopilot simply ends when its target has been unseen past
the window it already promised.

## Survey

Both autopilot ticks — `followTick` (VrFollow.kt) and
`walkToSitTick` (VrWalkToSit.kt) — promise the same rule:
a target unseen past `FOLLOW_STALE_MS` (10 s) is LOST,
never a walk at a stale fix. But both judged staleness
only *after* the waiting branch (no solved pose or no
region position). So while our own pose/position was
missing, an unseen target waited forever: the status line
said "(waiting)" indefinitely, and only a stick deflection
or the pose returning (then the stale check finally ran)
ended it. A wall clock that ran backwards was worse: the
stamp sat in the future, the age stayed negative, and the
target never aged at all.

The follow tick had a second hole the walk-to-sit tick
did not: it refreshed its stamp on any non-null target
position, including a non-finite one. A feed handing back
NaN coordinates every tick kept a vanished resident
"seen" forever, steering never (the waiting branch caught
the garbage) but also never expiring.

## Fix

- Both ticks judge staleness before the waiting branch:
  age past `FOLLOW_STALE_MS`, or a negative age (clock ran
  backwards, the steps 838–842 expiry family rule), ends
  the follow LOST / the walk LOST with no control and, for
  walk-to-sit, no sit request.
- A fresh fix still re-stamps to now before the check, so
  a target the feeds still carry never expires while we
  wait for a pose — waiting for our own fix is unchanged
  for a present target, including at the exact window edge
  (age == window still stands, as before).
- The follow tick only lets a finite position refresh the
  stamp, matching walk-to-sit: a garbage fix is no
  sighting, and the last finite position stands until the
  window ends it.

Stick cancel, arrival, run/walk steering and the status
lines are untouched.

## Verification

Harness section 898, 9 checks
(tools/ProbeHarnessFollowStaleWaiting.kt): unseen follow
lost while waiting, window edge still waits, present
target never expires while waiting (stamp re-arms),
non-finite fix is no sighting, backwards clock expires
both ticks, vanished seat lost while waiting, present
seat waits, and both sources judge staleness before
waiting. `verify.sh` compile list updated.

## Still owed

First run on a Quest: the 10 s window against real feed
gaps (region crossing, coarse-feed cadence) — too short
drops a follow the wearer wanted, too long walks at a
ghost. Layer 2 / face social cues remain blocked on the
linkpoint-base gaze→LookAt surface.

## Landing

Step landed Dec 25, 2026: remote
30b017f72bae5302b6dc867875b0935c4d8c5d48, tree
6ebfd393eba508ee69a20a5f99ebb884f3d3c6d2 verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200. Verify: whole `verify.sh`
run — harness PASS 9495 / FAIL 0 (section 898 all
9), Android compile passed, native 127 expected
(NDK gone). UNVERIFIED-ON-DEVICE.
