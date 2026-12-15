# M6 — pick teleport + snapshot (step 383)

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## The gap

Step 381's pick detail was read-only: it showed the
region name and global position and decoded the
snapshot id without rendering it ("an id is not a
picture"), so a pick could neither be teleported to
nor seen. Survey, verified in code: the record
(`AvatarPickDetail`) already carries everything
both verbs need — `simName`, `posGlobalX/Y/Z`,
`snapshotId` — and both precedents stand whole:
classified teleport (step 360, destination =
region name + globals modulo one 256 m tile, Z as
sent, validated to the teleport form's ranges,
honest refusals) and classified snapshot (step 361,
texture preview over the detail, fetched by id over
GetTexture through the trunk's TextureFetcher). So
this step mirrors them onto the pick detail. No new
wire, no trunk change, no SEAM entry owed.

## What landed

- `VrPickTeleport.kt` (pure): refusal in field order
  (no record "NO DETAIL YET", blank region "NO
  REGION", absent/non-finite/negative/out-of-range
  position "NO POSITION") and the destination
  (trimmed region, local X/Y globals modulo 256
  held in 0..256, Z as sent in 0..4096) — never a
  guessed place, a refusal sends nothing.
- `VrPickSnapshot.kt` (pure): refusal (no record,
  then null snapshot id "NO SNAPSHOT" — never
  fetched), the snapshot id, and the title (the
  pick's own name, "SNAPSHOT" when none sent).
- Panel: the pick band quarters into BACK /
  TELEPORT / SNAPSHOT / REFRESH (the classified
  detail band's quarter fractions on this band's
  y/h, gaps inert — a gap tap never reaches the
  full-width list REFRESH underneath; BACK's label
  shortens from BACK TO PICKS, its destination
  unchanged). TELEPORT dims while its lookup/send
  is in flight, REFRESH while a profile/detail
  request is. The step-381 harness band check now
  pins the quarters.
- Activity: TELEPORT sends through the standing
  machinery (`lookupRegionHandle` then
  `teleportTo`, send-first, arrival narrated by the
  standing teleport listeners routed to the profile
  while the pick stands open; a detail closed or
  replaced mid-lookup drops the send as "TELEPORT
  CANCELLED"; a second tap while in flight is
  inert). SNAPSHOT opens the texture preview over
  the profile (LOADING... until the decode lands,
  COULD NOT LOAD on failure, NOT CONNECTED / NO
  GETTEXTURE CAPABILITY named at once; BACK returns
  to the detail standing; closing the detail, the
  profile or the login clears picture and teleport
  state whole). Refusals name themselves on the
  profile status line.
- Harness section 437, 16 checks: destination
  arithmetic, tile boundary, trim/form agreement,
  every teleport refusal and its order, snapshot
  id/refusals/title, band quarters and inert gaps,
  rendering distinct (teleporting dims its quarter;
  picture/loading/failed distinct), picture-view
  BACK-only hit.

## Still owed

First run on a Quest. Classified teleport/snapshot
from the profile classified detail (step 382's
detail, reusing steps 360-361 the same way) is the
named next piece.

## Landing

Step landed Dec 15, 2026: remote
f873c17f565b685b7f5eef3afb9001dd110df120, tree
fd8fe4ca96763373706382baa7f4a7e3e31f62f6 verified
local = remote, sync gate OK, patch_ref 200, head
re-read separately. Verify: one run exit 0, "M2
verify OK", harness section 437 (16 checks), 5187
total. No vendored-trunk change, no SEAM entry
owed. UNVERIFIED-ON-DEVICE.
