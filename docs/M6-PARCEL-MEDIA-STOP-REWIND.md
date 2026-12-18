# M6 step 484 — parcel media STOP rewind

UNVERIFIED-ON-DEVICE.

## Survey

Steps 481–483 rewound a zero
commanded after a nonzero TIME
for parcel audio and video, and
each named the remainder: a STOP
after playing from zero with no
TIME ever commanded still
resumed where it stood. Survey
confirmed it in both paths. The
commanded time stands at zero
the whole play, so the seek
clock reads zero as already
asked; STOP resets the time to
the zero it already carried, no
seek is due, and the next PLAY
resumes the player or decoder
mid-stream instead of restarting
it. Pausing first met the same
silence. The clock cannot see
this one — only the state
transition can.

## What landed

- `xr/VrParcelMusic.kt`: the pure
  `parcelMediaStopRewind`
  (PLAYING or PAUSED into STOPPED
  at zero; STOPPED into STOPPED
  is no transition) and the
  `stopRewind` arm on
  `parcelMediaSeekDue` — zero due
  on the same stream whose clock
  stood at zero when the
  transition lands. A fresh
  stream (clock NaN), a new
  address, and a silenced stream
  still seek nothing: the first
  two already stand at zero, the
  third reopens fresh on return.
  The plan carries the state it
  saw (`lastPlaybackState`) out
  with the seek clock.
- `session/ParcelMediaVideo.kt`:
  the same `stopRewind` arm on
  `parcelVideoSeekDue`, the audio
  rule's twin.
- `session/ViewerSession.kt`:
  `applyParcelMedia` reads the
  feed's standing state before
  overwriting it and asks the
  shared rule; the rewind rides
  the live Seek or the pending
  seek into Start, as any other
  zero seek does.
- `QuestVrActivity.kt`: the
  activity carries
  `parcelMusicLastPlaybackState`
  beside the seek clock (cleared
  in `stopParcelMusic`), and each
  ParcelMediaCommandMessage's own
  playback rides its UI post into
  `applyParcelMusic` — a STOP and
  the PLAY after it landing
  before the UI thread runs apply
  in order, instead of both
  re-reading PLAYING off the
  connect and the rewind never
  being asked. No vendored file
  touched, so no SEAM divergence.
- Harness section 538
  (`tools/ProbeHarnessParcelMediaStopRewind.kt`),
  13 checks; the fixed verify.sh
  list gained the file (contents
  edited only, invocation
  unchanged). Section 535's
  source pin moved with the zero
  arm's new shape.

## Still owed

First run on a Quest: that STOP
then PLAY restarts parcel audio
and video from the beginning is
a device-run fact. HOME/reload,
Asset Blacklist and downloads
remain Joe's calls. DRM
preparation remains not taken.

## Landing

Step landed Dec 18, 2026: remote
2b67a436fd85c9bbce658465c21988aa36ead17b,
tree c4fcc1d57a9a12f40a9e35f1e9d77803a805ab68
verified local = remote, sync
gate OK, standing 422 on
ref-create, patch_ref 200, head
re-read separately. Verify: the
first run failed three older
source pins naming the seek
call's old shape (all 13 new
checks passed); pins moved and
the re-run passed the harness
(6427 total, section 538's 13
checks included) and the Android
compile stage, then the native
stage stopped exit 127 — the NDK
r27c tree is gone from this VM
(disk cleanup; no download
taken, source-only). This step
touches no native code, so the
stages covering it passed; the
native check is owed once an
NDK stands again.
UNVERIFIED-ON-DEVICE.
