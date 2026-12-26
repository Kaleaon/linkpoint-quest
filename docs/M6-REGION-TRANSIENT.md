# M6 step 870 — the old region's transient state dies with the region

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire.

## Survey

Step 869's candidate: the same transient family across a
region change, kick and teleport arrival within one login
— sitState's touched/sitting target, the media ids and
touchStatus standing there while follow/walk clear, the
old region's object judged in the new one.

Verified, and one wider in each direction:

- **Follow + walk-to-sit stand cleared** on all three
  (step 124), beside the world-sound and parcel-music
  stops. That is the precedent this step joins.
- **The session's page touch mostly stands cancelled**:
  a crossing/teleport re-enter calls
  `ViewerSession.clearWorld()` before the new circuit,
  and clearWorld cancels the touch (step 414). The
  **kick** is the exception — `RegionConnect.disconnect()`
  never clears the world, so a kick mid-hold left
  `mediaTouchActive` standing on the session, ready for
  the next grab to inherit.
- **The real set**: `sitState` (touched target full id +
  local id, sitting target + label, pose, confirmation,
  sit camera), `sitStatus`, `touchStatus`,
  `mediaTapLocalId` and `mediaTouchLocalId` cleared on
  none of the three. A local id is one region's
  numbering; the same number in the next region is a
  different object. Left standing after a move: the
  inspector guard could match that different object and
  open the old object's inspector; SIT ON OBJECT asked
  for an object that is not here (or walked to it);
  the status lines named the old region's ids; the tap
  mark suppressed the new object's inspector and kept a
  stale label; the touch mark diverted its drag into a
  page touch this region never began and ended that
  non-touch on release.
- **Wider, same family**: the teleport-retry return leg
  (`onTeleportRetry`) re-enters the region the teleport
  left on a fresh circuit — its objects renumber under
  the re-enter, and none of the transient state cleared
  there either. And in the connect, a staged sit/stand
  pulse (`pendingSitFlags`) and a pending object-sit
  target (`pendingSitTargetId`) cleared only on
  `disconnect()`; a re-enter closes the circuit
  directly, so a pulse staged in the old region rode
  the new region's first AgentUpdate and a pending
  target stood for a reply only the old simulator
  could send.

One distinction the survey forced: a **crossing** is not
a teleport. A seat can carry the avatar across a border
(a vehicle crossing), so the pose, the sitting object's
full id, the grid confirmation and the sit camera are
still the grid's truth after a crossing — only the
touched target and the local-id labels are the old
region's. A teleport arrival stands the avatar, a kick
and a failed re-enter end the connection, and the retry
return lands standing where the teleport left: nothing
survives those.

## Fix

- `VrSitState.afterRegionChange()` — the crossing form:
  touched target (full + local) and the sitting local
  id clear; pose, sitting full id, confirmation and
  sit camera stand. The status line reads "sitting on
  object ?" until a fresh grab names a target here,
  rather than naming the old region's number.
- `QuestVrActivity.clearRegionTransientState(next)` —
  one clear beside the follow/walk clears: sit state
  (the caller passes `afterRegionChange()` for a
  crossed region, `EMPTY` for failed / kick / teleport
  arrival / teleport-retry return), sit status, touch
  result, the session's page touch cancelled (the
  kick's need; a no-op where clearWorld already did
  it), and both media ids.
- `RegionConnect.closeCircuit()` clears the staged
  sit/stand pulse and the pending object-sit target,
  beside the other per-circuit resets. The teleport
  retry is deliberately not cleared there — its return
  leg rides the same teardown. `disconnect()`'s own
  clears stand.

Threading follows the standing precedents: the clears
run on the region scope beside the follow clears;
`sitState` is volatile, and the status/id writes join
the sit-response refusal's existing region-scope writes.

## Harness

Section 924, 10 checks: doc referenced, the helper body
whole, the crossed/failed branch, kick / teleport
arrival / retry-return clears, the crossing model
behaviour (targets and labels go, seat stands), the
closeCircuit pending-sit clear with the retry standing,
and the standing clears pinned — follow/walk, clearWorld's
touch cancel, step 869's fresh-login/Exit-VR media clears.

## First Quest run

Touch a chair, hold a media object, then cross a region
border (seated on a vehicle if one is handy), teleport
across regions, and get kicked mid-hold: in each new
region the first tap/drag is ordinary (inspector opens,
no page touch ends that never began), SIT ON OBJECT
says TOUCH AN OBJECT FIRST until a fresh grab, the
status lines name no old local id, and a vehicle seat
still reads sitting after the crossing with STAND UP
on the button. Stage a ground-sit and cross before the
pulse rides: no sit lands in the new region.

## Landing

Remote `ceacb4306914658bbe54e4e9e3d11c6c57dc6886`
(tree `30c1f1faa783c967bf12e3b72e22b75913d8316a`,
verified local = remote; gate OK, 422 standing,
patch 200, head re-read separately after the patch).
Harness section 924, 10 checks, 9755 total; whole
verify.sh passed harness + Android compile, native
127 expected (NDK gone). First verify run failed one
section-924 check (the doc name was split across a
comment line break); fixed and re-ran whole.
