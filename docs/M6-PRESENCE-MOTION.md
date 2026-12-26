# M6 step 843 — resident positions report motion instead of freezing at join

UNVERIFIED-ON-DEVICE.

## Survey

The scene recomputes presence from the snapshot every
frame, but its listener fired only when the plate
signature (agent id to plate text) changed — a resident
joining, leaving, or their name resolving, never motion.
The activity's copy therefore froze at join-time
positions, and every reader treated it as current: the
NEARBY radar plot and its row hit-test (the radar
comment even claimed the dot moved the frame the feed
said so), `followTargetPosition` (presence first, so
the autopilot walked to where the target stood when
they joined), give recipients, and the presence line.
Steps 838–842 expired frozen feeds; this one was never
frozen — it was simply never reported.

## What landed

- `PRESENCE_MOTION_REPORT_M` = 0.5 m +
  `presenceMovedEnough(previous, next)`
  (ResidentPresence.kt): true when the resident set
  changed (a join or leave counts — the plate signature
  covers only the plated subset, so a resident past
  `NAMEPLATE_MAX_COUNT` joining or leaving would
  otherwise never be heard) or some resident present in
  both moved at least the threshold from their position
  in the last REPORTED presence, so small steps
  accumulate across frames. A non-finite position on
  either side never trips the gate on distance alone
  (`presenceFromSnapshot` drops non-finite positions, so
  they arrive and leave through the set change) — the
  gate can neither wedge shut nor spam open on garbage
  coordinates. Half a metre is a starting value: small
  against the 32 m plate range, large enough that
  standing jitter does not report every frame. Tune
  on-device.
- The scene tracks `lastNotifiedPresence` and invokes a
  new `presenceMotionListener` when the gate trips,
  separate from the set-change listener so motion never
  repaints the status line or re-runs name resolution.
  Either listener firing updates the baseline;
  `clearNameplates` resets it and still reports EMPTY
  through the set-change listener (including a resident
  heard about only through motion).
- The activity wires the motion listener to refresh its
  copy and nothing else. The false radar comment now
  says what actually happens. Nameplate drawing is
  unchanged.

Shell-owned only; no trunk change, so no SEAM entry is
owed. No new wire: nothing is sent, the shell simply
stops reading positions from join time.

## Verification

Harness section 897, 10 checks
(tools/ProbeHarnessPresenceMotion.kt): threshold value,
jitter under it stays quiet, at and past it reports,
small steps accumulate against the last report,
empty-to-empty never reports, join/leave counts, one
mover among many, non-finite positions neither wedge
nor spam, the scene gating motion on its own listener,
and the activity only refreshing its copy. `verify.sh`
list updated (the harness file joins the compile line).

## Still owed

First run on a Quest: the 0.5 m threshold against real
standing jitter and walking speed (too small repaints
the radar constantly, too large lags the follow), plus
the coarse feed rate against step 842's 15 s window.
Layer 2 / face social cues remain blocked on the
linkpoint-base gaze→LookAt surface.

## Landing

Step landed Dec 25, 2026: remote
bed01e9a8a7cbbbcc55ae94586802c32fb23109f, tree
4f92d9ae8036473509bfd33c44ae6129090b41c6 verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200. Verify: whole `verify.sh`
run — harness PASS 9486 / FAIL 0 (section 897 all
10), Android compile passed, native 127 expected
(NDK gone). UNVERIFIED-ON-DEVICE.
