# M6 — profile classified teleport + snapshot (step 384)

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## The gap

Step 382's profile classified detail was read-only:
the band halved into BACK TO CLASSIFIEDS and
REFRESH, while the search view's classified detail
could already teleport to the classified (step
360) and show its snapshot picture (step 361), and
the pick detail gained both verbs in step 383.
Survey, verified in code: the record
(`AvatarClassifiedDetail`) already carries
everything both verbs need — `simName`,
`posGlobalX/Y/Z`, `snapshotId` — and both pure
models stand whole (`classifiedTeleportRefusal` /
`classifiedTeleportDestination`,
`classifiedSnapshotRefusal` / `classifiedSnapshotId`
/ `classifiedSnapshotTitle`). So this step wires
the profile detail to the standing machinery and
adds no new model. No new wire, no trunk change,
no SEAM entry owed.

## What landed

- Panel: the profile classified band quarters
  into BACK / TELEPORT / SNAPSHOT / REFRESH on the
  pick band's own quarter rects (step 383 — one
  geometry for both profile details, gaps inert,
  a gap tap never reaches the full-width list
  REFRESH underneath; BACK's label shortens from
  BACK TO CLASSIFIEDS, its destination unchanged).
  Both detail bands now draw through one shared
  quarter helper. TELEPORT dims while its
  lookup/send is in flight, REFRESH while a
  profile/detail request is. The step-382 harness
  band check now pins the quarters.
- Activity: TELEPORT sends through the standing
  machinery (`lookupRegionHandle` then
  `teleportTo`, send-first, arrival narrated by
  the standing teleport listeners routed to the
  profile while the classified stands open; a
  detail closed or replaced mid-lookup drops the
  send as "TELEPORT CANCELLED" — the token
  catches a close-and-reopen of the same
  classified, the open id a replacement; a second
  tap while in flight is inert). SNAPSHOT opens
  the texture preview over the profile (LOADING...
  until the decode lands, COULD NOT LOAD on
  failure, NOT CONNECTED / NO GETTEXTURE
  CAPABILITY named at once; BACK returns to the
  detail standing; closing the detail, cycling
  off the tab, the profile, the panel or the
  login clears picture and teleport state whole
  through `clearProfileClassifiedDetail`). The
  profile detail's teleport/snapshot state is its
  own, distinct from the search view's, so the
  two details never paint over each other.
  Refusals name themselves on the profile status
  line and send/fetch nothing: NO DETAIL YET
  before the record answers, NO REGION on a blank
  region name, NO POSITION on an absent /
  non-finite / negative / out-of-range position,
  NO SNAPSHOT when the record carries no snapshot
  id (the null id is never fetched).
- The added click branches pushed `onPanelClick`
  past the JVM 64 KB method limit (MethodTooLarge
  in the Android compile, harness all-pass), so
  the profile click branches (pick/classified
  snapshot sub-views + resident profile) moved
  verbatim into `handleProfileClick` behind one
  call — no behaviour change.
- Harness section 438, 17 checks: destination
  arithmetic, tile boundary, trim/form agreement,
  every teleport refusal and its order, snapshot
  id/refusals/title, classified quarters sharing
  the pick rects, band quarter hits and inert
  gaps, rendering distinct (teleporting dims its
  quarter; picture/loading/failed distinct),
  picture-view BACK-only hit.

## Still owed

First run on a Quest.

## Landing

Step landed Dec 15, 2026: remote
778aa1b3d5314bae463fe4958497ec04b2149dd6, tree
adc09ed40313f7084e10efd918423d564663f08d verified
local = remote, sync gate OK, patch_ref 200, head
re-read separately. Verify: run 1 sole failures two
timing flakes (texture-fetcher connect, kick
mid-handshake; all 17 new checks PASS), run 2
harness all-pass then MethodTooLarge on
onPanelClick in the Android compile (fixed by the
handleProfileClick extraction above), run 3 sole
failure the kick timing flake, run 4 exit 0, "M2
verify OK", harness section 438 (17 checks), 5204
total. No vendored-trunk change, no SEAM entry
owed. UNVERIFIED-ON-DEVICE.
