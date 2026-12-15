# M6 — autopilot walk-to-sit (step 369)

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## The gap

SIT ON OBJECT (step 31) fired AgentRequestSit from
wherever the wearer stood. The touched object is
usually in reach — it was grabbed — but a grab from
across a parcel (laser reach is long in VR) or a seat
that moved since the touch meant the request went out
from far away and the grid refused it, leaving
UNABLE TO SIT ON OBJECT (step 351) as the only answer.
The stock viewer's sit autopilot walks to the seat
first; step 351 named the autopilot walk-to-sit as its
not-run remainder, and step 368's session note named
it as this step's candidate.

## What landed

- Pure model `VrWalkToSit.kt`: the walk state (seat
  ids + last known region position, stamped), the
  tick with the follow autopilot's discipline (step
  124) — stick cancels, fresh position refreshes the
  stamp, no pose/position waits, target unseen past
  `FOLLOW_STALE_MS` ends LOST, inside the 2 m arrive
  circle (`FOLLOW_ARRIVE_M`) ends ARRIVED, past
  `FOLLOW_RUN_M` runs — steering through the follow's
  own `followControlFor` (AT_POS, FAST_AT far, body
  facing the seat, head free). `walkToSitNeeded` walks
  only on a known distance past the circle; unknown
  distance (object not in the store, no region
  position) keeps the immediate request, never a walk
  at an invented fix. Distances horizontal, like the
  follow's.
- Activity: a far SIT ON OBJECT tap starts the walk
  (status `WALKING TO OBJECT <id> - TAP SIT TO STOP`,
  button reads `STOP WALK <id>`, flat line gains
  `— Walking to sit on object <id>` with
  waiting/running suffixes); arrival sends the same
  `requestSitOnObject` the near tap always used
  (extracted as `sendSitOnObject`, pose records only
  after the send). The target position refreshes from
  the scene store's world transform every frame, so a
  moving seat is walked to where it is. A second tap,
  a stick deflection, ground-sit/stand, starting a
  follow, and every place the follow ends (Exit VR,
  fresh login, region change, kick, teleport arrival)
  end the walk with no sit request; starting the walk
  cancels any follow — one steering owner, sharing
  the follow's control slot and locomotion merge.
- Sit panel: `SitPanelState.walkToSit` drives the
  STOP WALK label; no rect moves.

No new wire, no trunk change, no SEAM entry: the walk
rides the already-vendored AgentUpdate control flags
and the step-351 sit handshake completes the seat.

## Honest remainder

The grid-set AutoPilot flag on AvatarSitResponse
still confirms at once (step 351): by then this walk
has put the avatar in reach, and the grid remains the
final arbiter if it has not. A seat whose sit target
sits away from its origin still needs the offset the
sim offers (step 31's remainder) — the walk aims at
the object's origin, inside the same 2 m circle.

Harness section 423, 14 checks. UNVERIFIED-ON-DEVICE.

## Landing

Step 369 landed Dec 15, 2026 (remote
d22596d4942912240838fdd5d4a7a66d925416aa). Harness
section 423, 14 checks, 5004 total; verify exit 0
"M2 verify OK". UNVERIFIED-ON-DEVICE.
