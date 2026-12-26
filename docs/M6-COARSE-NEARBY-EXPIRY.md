# M6 step 842 — a frozen coarse nearby list expires when the feed dies

UNVERIFIED-ON-DEVICE.

## Survey

Steps 838–841 expired the capture feed's frozen state
(face frame, object drag, panel pointer, driven pose).
The coarse nearby feed had the same hole one feed over:
`CoarseNearby` carried no timestamp and
`QuestVrActivity.lastCoarseNearby` stood until the
session reset, so a stalled `CoarseLocationUpdate`
froze the REGION radar on residents who had left —
dots, rows and the known flag all reading a list nobody
reported any more. Worse, `followTargetPosition` reads
the coarse entries region-wide, and the follow tick's
stale stamp only ages on a null position, which a frozen
list never yields: the autopilot kept walking to where
the target stood when the feed died, forever. Typing
presence already expires (15 s, step 7) and script
dialogs/questions clear with the session, so neither
was the gap.

## What landed

- `CoarseNearby.receivedAtMs` dates the list at receipt
  (`coarseNearbyFor` takes the caller's clock; the
  listener passes `System.currentTimeMillis()`).
- `COARSE_NEARBY_MAX_AGE_MS` = 15 s +
  `coarseNearbyExpired(nearby, nowMs)` /
  `coarseNearbyLive(nearby, nowMs)`
  (VrCoarseNearby.kt). The feed is periodic and its
  rate on a live region is unmeasured here
  (docs/M6-COARSE-NEARBY.md), so the window matches the
  typing presence's: generous against a slow feed,
  finite against a dead one. A clock that ran backwards
  expires too, an undated list never reads as live, and
  an empty list is never expired. A starting value to
  tune on-device.
- Every reader judges the live value through the
  activity's `currentCoarseNearby()` — the REGION radar
  plot and its known flag (judged once, so they agree),
  the radar row hit-test, the radar-filter status, and
  the follow tick's coarse position. Judged at read,
  like the typing prune; the volatile the region scope
  writes is never rewritten by a reader. A dead feed
  now reads NOT CONNECTED with an empty plot, and the
  follow goes lost on its stale stamp instead of
  walking to a frozen position.

Shell-owned only; no trunk change, so no SEAM entry is
owed. No new wire: nothing is sent, the shell simply
stops trusting positions the feed no longer reports.

## Verification

Harness section 896, 10 checks
(tools/ProbeHarnessCoarseNearbyExpiry.kt): window
value, slow feed keeps the list at the boundary, dead
feed expires it, empty list is a no-op, backwards clock
expires, undated never reads live, a fresher update
refreshes the window, the list dated at decode, the
listener dating it with no direct frozen readers left,
and the follow tick reading the live list. `verify.sh`
list updated (the harness file joins the compile line).

## Still owed

First run on a Quest: the coarse feed's real update
rate against the 15 s window (a slower live feed would
blink the REGION plot empty between updates — measure
before tuning). Layer 2 / face social cues remain
blocked on the linkpoint-base gaze→LookAt surface.

## Landing

Step landed Dec 25, 2026: remote
bc546f8f3667891d2b6957e2a63dbbc55785a3ee, tree
929d07fa13fa7ba04efed3a2e823c104a5834ee5 verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200. Verify: whole `verify.sh`
run — harness PASS 9476 / FAIL 0 (section 896 all
10, confirmed from the compiled classes), Android
compile passed, native 127 expected (NDK gone).
UNVERIFIED-ON-DEVICE.
