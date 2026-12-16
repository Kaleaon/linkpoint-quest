# M6 step 387 — SimulatorViewerTime dispatch

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 386's undispatched-inbound survey left two
decoded `Incoming` types with no RegionConnect arm:
`SimulatorViewerTime` and `TerrainLayer`. This step
takes `SimulatorViewerTime` (Low 150): the vendored
trunk decodes it whole — `usecSinceStart`,
`secPerDay`, `secPerYear`, `sunDirection`,
`sunPhase`, `sunAngVelocity` (single TimeInfo block,
no AgentData) — but with no dispatch arm every
message fell into the else-drop and the shell held
no simulator clock.

The trunk flat viewer's shape is the reference:
`ViewerTime` stores the message plus a wall-clock
`receivedAtMs` anchor, `spaceTimeUsecAt(nowMs)`
dead-reckons `usecSinceStart + (nowMs -
receivedAtMs) * 1000`, and `sunPhaseToHours(phase)`
converts the phase (radians, 0 = 06:00 sunrise,
pi/2 = 12:00, pi = 18:00, 3pi/2 = 00:00). The
official viewer keeps only UsecSinceStart — SunPhase
and SunDirection are decoded and explicitly ignored
there, and the EEP day cycle comes from wall-clock
+ day offset — so this step does NOT wire the sun
fields into environment sampling; they ride for
diagnostics only.

## What landed

- Pure `VrViewerTime.kt` (quest/session): the
  `VrViewerTime` data class mirroring the trunk
  `ViewerTime` fields + `receivedAtMs`,
  `spaceTimeUsecAt`, `sunPhaseToHours` (phases
  outside 0..2pi wrap), and the pure
  `viewerTimeFrom(message, receivedAtMs)` apply
  function. The trunk decode always yields vec3 sun
  arrays; a short array reads its missing components
  as 0 rather than crashing a reader, and the arrays
  are copied so mutating the message cannot rewrite
  the standing clock. No wire rules invented.
- The shell `ViewerSession` stores it: `viewerTime`
  field, `applyViewerTime(message, receivedAtMs)`
  (ignored after disconnect; a second message
  replaces wholesale and re-anchors), and
  `spaceTimeUsecNow(nowMs)` (null before the first
  message). It clears on disconnect AND on
  `clearWorld`: the counter is per-simulator, so a
  stale anchor carried across a crossing would
  dead-reckon the old sim's clock as the new one's.
  The environment sample deliberately stands across
  a crossing until replaced; a clock cannot.
- RegionConnect: a new `SimulatorViewerTime` arm
  beside `GenericStreaming`, anchored with the
  existing injected `retryClock()` wall clock — no
  new clock parameter. Nothing is sent back.
- Harness section 441, 16 checks: apply stores every
  field + anchor, dead-reckon at the anchor and
  later (model and session reader), reader null
  before the first message, `sunPhaseToHours` at
  0 / pi/2 / pi / 3pi/2 plus wrap past 2pi and
  negative wrap, second message replaces and
  re-anchors, clear on `clearWorld`, clear on
  disconnect with later messages refused, short sun
  arrays read as zero-padded, standing clock copied
  from the message arrays.

## Still owed

First run on a Quest. `TerrainLayer` (LayerData
heightfield) is the remaining undispatched decoded
type — there is no terrain decoder in the trunk, so
it is a later chunk of its own. The renderer reader
for `overridesFor` (step 386) is likewise still
owed. Asset Blacklist only if Joe wants it.

## Landing

Step landed Dec 15, 2026: remote
e98e60483c0d59c7b4d3ca5f5448b049c45b5e2d, tree
9bb554f90f14ae3e2bad9e75f90044df85da1645 verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: run 1 exit 1 on one new check (the negative
sun-phase wrap landed a float hair under midnight,
23.9999996 vs 0 — the harness comparison is now
circular), run 2 exit 0, "M2 verify OK", harness
section 441 (16 checks), 5252 total.
No vendored-trunk change, no SEAM entry owed.
UNVERIFIED-ON-DEVICE.
