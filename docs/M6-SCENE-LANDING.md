# M6 step 865 — the scene belongs to its login

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire.

## Survey

Step 864's candidate: the remaining non-launch async
landings — the presence listener / scene snapshot provider
across re-login, and the media-decoder and sound-backend
callbacks. The callbacks themselves mostly stand: the
media source's frame/failure/position/history callbacks
read the standing session and the manager's URL check
retires nothing on a stale death; the frame loop's
snapshot provider re-reads `viewerSession` per frame; a
fresh login already stops the world sounds and the parcel
music.

The unjudged family was the world scene's construction.
`SyncedWorldScene` took four inputs **by value** while
every other input is a provider lambda re-read per frame:
the snapshot provider, the worn-mesh resolver, the
baked-texture resolver, and the attachment-face resolver.
The scene is built on Enter VR, and the login panel is
shown in VR precisely when no session stands yet — so
Enter VR before login built the scene with a null
provider and null resolvers, and the world never arrived
after login until Exit VR and re-enter (the factory
comment claimed the sky drew "until a snapshot arrives";
none could). A re-login in VR was the mirror image: the
scene kept drawing the old session's region, ticking the
old login's resolvers against the old connect's fetchers,
and feeding the presence listener the old residents —
whose unresolved ids then rode the step-864 name ask on
the new connect.

Beside it, `ViewerSession.disconnect()` had no production
caller at all. A fresh login replaced the session without
disconnecting the old one, so its media decoders were
never stopped (the step-410 comment claimed "the old
session's disconnect already delivered its stops" — it
had not, because nothing called it): an old login's page
or stream kept playing into the new login, its callbacks
landing on the new session and status lines. The
presence record and a playing sound preview likewise
survived into the new login untouched.

## Fix

- The four scene inputs are provider lambdas like the
  rest (`snapshotProvider`, `wornMeshProvider`,
  `bakedTexturesProvider`,
  `attachmentFaceTexturesProvider`), read once per frame
  from the activity's standing fields. A scene built
  before login picks the world up when the login lands;
  a re-login swaps the region, the resolvers, and the
  presence feed with the session.
- No worn-mesh resolver (between logins) clears
  `wornMeshState` to EMPTY, so the old login's
  attachments never draw into the new one; the baked and
  attachment-face ticks already read empty when their
  resolver is null.
- A fresh login disconnects the old session before
  replacing it — its decoders stop through its own
  command hook, its store clears — and drops the
  presence record and stops the sound preview (channel
  stopped, state IDLE) beside the world-sound and
  parcel-music stops that already stood.

## Verify

Harness section 919, 10 checks. First Quest run: Enter
VR before login, log in from the panel — the world
arrives without Exit/re-enter; re-login in VR (ideally
as a different account) with media playing and a sound
preview running — both stop, the old region and its
nameplates leave, the new region draws.
