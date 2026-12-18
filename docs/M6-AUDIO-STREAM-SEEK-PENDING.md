# M6 step 471 — audio stream seek issued while paused stands pending

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Step 468 stood the wanted stream's
seek as SEEKING. A fresh survey of the
same player found the seek that never
stood: the parcel plan seeks the media
whenever the simulator's playback time
moves, wanted or not
(`parcelMusicPlan`'s seek is not gated
on the media being wanted), yet the
seek rule ignored an unwanted seek —
no flag, no listener stand. Play
pressed before that seek completed
started the player against it and read
PLAYING through the seek's silence,
the exact word step 468 removed.
Pausing mid-seek cleared the flag the
same way, so play again before
completion did it too.

## What landed

- `xr/VrParcelMusic.kt`: `AudioStreamSeek`
  gains `PENDING` — a seek issued while
  unwanted (and not ended) stands
  pending; its completion while still
  unwanted is quiet, while wanted it
  resumes as before. Section 522's
  unwanted-seek pin moved to the new
  word.
- `audio/StreamPlayer.kt`: a pending
  seek sets the `seeking` flag without
  the SEEKING word (PAUSED stands);
  apply reads SEEKING when play is
  asked while the flag stands and the
  start stays gated on it; pausing no
  longer clears the flag — only the
  seek's completion, the end, an error
  or release does. No new status word,
  nothing told to the sim. The port
  blob SHA moved, SEAM divergence
  recorded.
- Harness section 525
  (`tools/ProbeHarnessAudioStreamSeekPending.kt`),
  13 checks; the fixed verify.sh list
  gained the file (contents edited
  only, invocation unchanged).

## Still owed

First run on a Quest: that a seek
issued while the parcel media is
paused, then played before it
completes, reads SEEKING on device
until the seek lands, is a device-run
fact.
HOME/reload, Asset Blacklist and
downloads remain Joe's calls. DRM
preparation remains not taken.

## Landing

Step landed Dec 17, 2026: remote
9f6ea746157b19285b0e6d9c70fc427044df1fab,
tree a492ab10686339ee0756b243979dde9d659e3f8c verified
local = remote, sync gate OK,
standing 422 on ref-create, patch_ref
200, head re-read separately. Verify:
the fixed verify.sh passed the harness
(6258 total, section 525's 13 checks
included) and the Android compile
stage, then the native stage stopped
exit 127 — the NDK r27c tree is gone
from this VM (disk cleanup; no
download taken, source-only). This
step touches no native code, so the
stages covering it passed; the native
check is owed once an NDK stands
again.
UNVERIFIED-ON-DEVICE.
