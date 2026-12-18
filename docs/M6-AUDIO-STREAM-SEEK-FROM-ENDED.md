# M6 step 485 — parcel audio seek from ended

UNVERIFIED-ON-DEVICE.

## Survey

Step 466 stood a non-looping parcel
audio stream ended while the
simulator still commands PLAYING,
and `seekNow` already cleared that
end for a deliberate move. Survey
found the move itself dropped: a
TIME commanded after the end (the
plan still emits the seek, play
still standing) reached a player in
MediaPlayer's PlaybackCompleted
state, which `seekTo` does not
start, and the seek-complete
listener only flipped the status
word to PLAYING. The want never
toggled — step 466's replay needs
play asked again after not asking —
and the plan is applied on parcel
events, settings and taps, not per
frame, so nothing re-applied it:
the commanded position stood
silent under a PLAYING word until
some later event happened to land.
A stall standing across the seek
met the same silence twice over:
seek-complete read BUFFERING,
stall-end read PLAYING, and the
player still never started.

## What landed

- `xr/VrParcelMusic.kt`: the pure
  `audioStreamSeekFromEndedResumes`
  — a seek that began from the
  ended state resumes when wanted,
  with no stall or seek still
  standing. An ordinary seek needs
  no resume (the playing player
  carries on platform-side) and an
  unwanted seek stays paused for
  the PLAY that follows.
- `audio/StreamPlayer.kt`: the
  `seekFromEnded` flag, set in
  `seekNow` where the end is
  cleared. Seek-complete resumes
  through the player's own
  `apply()` (still the only
  starter) instead of only flipping
  the word; a stall standing at
  seek-complete holds the flag for
  stall-end, which resumes the same
  way, and a seek still standing at
  stall-end holds it for
  seek-complete. An unwanted seek
  clears the flag unless a stall
  stands (PLAY pressed during that
  stall is then resumed at its
  end). End, error, open failure
  and release clear the flag with
  the seek and stall flags. The
  ported file's divergence is
  recorded in docs/SEAM.md and its
  blob pin moved with it.
- Harness section 539
  (`tools/ProbeHarnessAudioStreamSeekFromEnded.kt`),
  13 checks; the fixed verify.sh
  list gained the file (contents
  edited only, invocation
  unchanged).

## Still owed

First run on a Quest: that a TIME
commanded after a non-looping
parcel audio stream ends sounds
from the commanded position is a
device-run fact. The parcel-video
decoder's seek after completion
(`AndroidMediaDecoderSource.seek`
likewise only seekTo) is the next
survey item, not taken here.
HOME/reload, Asset Blacklist and
downloads remain Joe's calls. DRM
preparation remains not taken.

## Landing

Step landed Dec 18, 2026: remote
5a77d8dc6e1b69ebfa5b65ee04ccf50bd2e35081,
tree 44d2e1c8508cda5edce0aa2512c08a1d2f49581d
verified local = remote, sync
gate OK, standing 422 on
ref-create, patch_ref 200, head
re-read separately. Verify: the
first run failed the ported-blob
pin, one older source pin naming
the error state's old shape, and
a kick timing check (all 13 new
checks passed); pins moved, the
second run was SIGTERM'd
mid-harness, and the third passed
the harness (6440 total, section
539's 13 checks included) and the
Android compile stage, then the
native stage stopped exit 127 —
the NDK r27c tree is gone from
this VM (disk cleanup; no
download taken, source-only).
This step touches no native code,
so the stages covering it passed;
the native check is owed once an
NDK stands again.
UNVERIFIED-ON-DEVICE.
