# M6 step 524 — object interaction / coarse-nearby secrets never ride a toString

UNVERIFIED-ON-DEVICE.

## Survey

Steps 490–523 redacted the login,
capture, keyboard, conversation,
stored-log, script-dialog, friendship,
teleport, inventory-offer, group
notice / invite, group / classified,
membership, title, group-search,
profile, search, notes, notecard,
inventory, landmark, teleport-history,
saved-account, radar, mute-list,
object-inspect, pay, transactions,
objects, parcel, estate, media, wear,
outfit, animation, gesture, worn-mesh,
attachment-texture, render-plan,
xr / scene-draw, native-bridge facts /
session, build-config / friends,
group / inventory panel, chat / IM
panel and settings / capture panel
types. This step surveyed the object
interaction / coarse-nearby types
named next. The panel pointer's hit,
laser and click were redacted at step
518, but the world-side twin was not:
the object touch ray printed the
controller aim origin and direction
whole, and its hit the struck point,
the object-local point and the face
uv / st. The drag events and state
nested that hit beside the grab offset
and grab position, and the highlight
plan printed its twelve outline edges.
The coarse feed printed every
resident's region position and our own
slot. Beside them, the Touch state
nested its two hands whole (the hands
themselves redacted at step 518), and
the follow types printed the followed
resident's name, last position and
steering yaw. Judged public and left
alone, on the standing precedents: the
object arm / tap words (ids and price
only, the step-521 tap precedent),
`ObjectsCounts` (counts), the radar
rows / dots and resident presence
(names redacted at step 512; offsets
and distances stay on that precedent),
the enums, and the non-data drag /
pointer classes. Shell-owned files
only, so no SEAM entry is owed; no
vendored trunk type is touched (the
hit and edges stand redacted in their
shell wrappers).

## Change

- Sixteen new overrides:
  `ObjectTouchRay` its aim origin and
  direction redacted; `ObjectTouchHit`
  distance, point, object-local point
  and face uv / st redacted;
  `ObjectDragEvent.Grabbed` / `Moved` /
  `Released` the grab hit redacted,
  offset and grab position redacted,
  current hit as presence;
  `ObjectDragState` hits and last event
  as presence, drag distance redacted;
  `HighlightEdge` centre, rotation and
  scale redacted; `ObjectHighlightPlan`
  its edges as a redacted count;
  `CoarseNearbyEntry` and `CoarseYou`
  their region positions redacted;
  `CoarseNearby` its entries as a
  redacted count and our slot as
  presence; `TouchState` its hands
  whole redacted; `FollowTarget` the
  resident's name and position
  redacted, `FollowState` its target as
  presence, `FollowControl` its
  steering yaw redacted, `FollowTick`
  state redacted and control as
  presence.
- Ids, timestamps, counts, hand,
  face index, distance on the coarse
  entry, modes and flags stay. The
  fields themselves are untouched, so
  the drag, radar and follow paths
  read the same values.

## Verification

Harness section 578, 8 checks: every
word hides its values and stands
redacted with counts / kinds / flags
while the values still reach their
fields; a list of the types hides
every value; all sixteen overrides
stand in source. No check claims an
object interaction ran on a headset.

## Landing

Step landed Dec 19, 2026: remote
3cc7ba9787d5f48b7c502857ab3a670585d085cd,
tree 3fe83af0d9ef2f695a84abf11ee681e7fbaca7d4
verified local = remote, sync gate
OK, standing 422 on ref-create,
patch_ref 200, head re-read
separately. Verify: first fixed
verify.sh run passed section 578 with
two unrelated timing flakes (connect
re-enter, Teleport listeners) and one
stale TouchLocomotion override-count
check (updated); second harness all
PASS (6922 checks) + Android compile
passed, native exit 127 (NDK gone).
This step touches no native code.
UNVERIFIED-ON-DEVICE.
