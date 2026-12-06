# M2 follow-up — rig placement

The tracked head + controllers live in the runtime's LOCAL space
(Y-up, −Z forward, origin at the tracking origin), while the world
the renderer draws lives in region space (SL world, z-up, metres
from the region corner). Until this step landed, the frame loop
fed the raw LOCAL head pose straight into `StereoHeadPose` — whose
contract is SL world — so the camera sat near the LOCAL origin
while the objects stood at region coordinates: ~180 m away for a
typical spawn, past the 128 m draw distance, and the world culled
to sky. The head orientation was misread the same way (a LOCAL
identity looks along −Z with +Y up; the rig reads it as SL
identity, +X with +Z up — a 90° error). Nothing in-world could be
in the right place until the rig was placed.

## The placement

The avatar's region position (feet, from
`RegionConnect.cameraPosition` — the simulator's word, via
`followOwnAvatar`) plus the frame rotation that carries
avatar-local directions into region directions. Avatar-local is
the pose solvers' space (z-up, +X facing, origin on the
tracking-origin floor — docs/M3-SAMPLING.md): a point there is the
wearer's offset from their own feet, and the region image is the
feet plus that offset rotated by the frame rotation. The frame
rotation is the snap-turn offset plus the pose-calibration offset
— exactly the rotation the grid egress already applies to the
body yaw (`PoseAgentUpdate.poseRotations`: body yaw = torso yaw +
snap-turn + calibration) — so the wearer sees the world from the
same facing the grid sees, and the local avatar body (whose
entity rotation carries the same offset, M4 step 2) faces the
same way as the camera. The torso yaw cancels out of the
placement (region yaw − torso yaw = snap-turn + calibration), so
the placement needs no solved pose — only the located head pose,
the avatar's region position, and the frame offset.

The LOCAL → avatar-local basis change is the same mapping the
sampler already uses (`xrPositionToAvatarLocal` /
`xrOrientationToAvatarLocal`): a LOCAL point (x, y, z) becomes
(−z, −x, y) in avatar-local, and a LOCAL rotation is rebuilt
from its forward (−Z) and up (+Y) axes through the same change,
so a LOCAL identity stays identity in avatar-local space.

## What moves, what stays LOCAL

Moves into region space — the three things the Filament scene
draws:

- the render camera (`FrameLoop` builds the placed head pose
  and hands it to `driver.beginFrame`);
- the panel pointer's laser (`SyncedWorldScene.updateLaser`
  places both endpoints when a placement stands);
- the capture indicator dots (planned from the LOCAL pose, then
  placed before mirroring).

The scene's cull distances, nameplate ranges, and body anchor
all read the placed eye position, so they are region-consistent
now too.

Stays LOCAL:

- the panel quad layer (the runtime places it in LOCAL space);
- the panel pointer (the quad is LOCAL);
- the capture sampler (it converts LOCAL to avatar-local
  itself);
- the indicator plan's *input* (its math is LOCAL-convention;
  the plan itself is placed before mirroring).

## Failure behaviour

A null placement (before login — no region connect yet) means
"draw as before": the camera stays on the raw LOCAL pose and the
world is sky-only anyway. A placement that cannot place the pose
(malformed arrays, a non-finite entry, a non-finite placement)
renders the verbatim LOCAL pose — the pre-placement behaviour,
never a crash and never a guessed pose. A non-finite point or
rotation passed to the point/rotation placers stays where it was.
The activity's placement provider returns null when there is no
region connect, and the frame offset is the snap-turn offset plus
the calibration offset (both 0 before any turn or calibration).

## Calibration, corrected

The old calibration doc said calibration changes nothing about
where the local avatar is drawn. That no longer holds once the
body is drawn in region space: the local avatar's *bones* stay
raw (the mesh head is pinned to the tracked head), while the
*entity rotation* carries the whole frame offset (snap-turn +
calibration) — so the body faces the same way as the camera.
`PoseCalibration.kt` and docs/M3-CALIBRATION.md say this now.

## Verification

Harness section 76 (15 checks): identity-offset head, 90°-offset
facing, forward step through the offset, both eye poses with
FOVs carried, null eyes, malformed inputs refused, point mapping
through the offset, rotation composition, laser endpoints,
indicator plan, placed camera in the loop, verbatim LOCAL camera
with no placement, fallback when the placement goes away, panel
quad layer staying LOCAL while the camera is placed, indicator
dots placed with the camera.

One check-writing note, kept so the next tolerance question does
not re-open it: the placed eyes round-trip through Float `Vec3`,
whose ulp near 128 m is ~1.5e-5, so the placed-eye checks use a
1e-4 tolerance — a 1e-6 tolerance fails on the Float rounding
alone, and the code is correct at that precision. The LOCAL
verbatim checks stay at 1e-9: the driver carries those in
Double.

## Status

Landed on main (commit — see the remote head below). Everything
here is UNVERIFIED-ON-DEVICE until a real Quest runs it: the
placement is pure geometry verified against the harness, but the
first live run is still owed, and it is the run that will show
whether the world actually sits in front of the wearer.

Remote head after landing:
`e231c10fd3c842b3bc8f377ec53b666050a2d822`.
