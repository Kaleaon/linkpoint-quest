# M6 step 468 — audio stream seeking, stands

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Steps 466–467 stood the parcel audio
`StreamPlayer`'s ended and buffering
states. A fresh survey of the same
player found its seek standing silent:
`seekTo` is asynchronous, yet no
seek-complete listener stood — prepared,
completion, error and (since step 467)
info were the only listeners — so a
wanted stream read PLAYING through the
seek's silence, the MUSIC row claimed a
position not yet reached, and nothing
marked when the seek actually landed.
The VIDEO decoder got its seek-complete
handling long before; the audio stream
never did.

## What landed

- `xr/VrParcelMusic.kt` gains the pure
  rule beside step 467's:
  `AudioStreamSeek`
  (SEEKS / RESUMES / IGNORED) and
  `audioStreamSeek(completed,
  wantPlaying, ended)` — a seek stands
  only on a stream wanted playing and
  not ended, its completion resumes only
  that same stream, every other seek is
  ignored. The MUSIC row's status line
  gains the SEEKING word.
- `audio/StreamPlayer.kt` gains
  `StreamStatus.SEEKING`, a per-player
  `seeking` flag, and the seek-complete
  listener (predates minSdk 29, no gate):
  `seekTo` on a wanted, unended stream
  stands SEEKING before the seek is
  issued; completion clears the flag and
  resumes to BUFFERING if a stall still
  stands, else PLAYING. A buffering end
  during a seek no longer flips the word
  to PLAYING. `apply()` gates its one
  `start()` on `!seeking`, so the
  per-frame plan cannot restart against
  the seek; unwanting a seeking stream
  pauses it and clears the flag;
  completion, error, a new address or
  release clear it with the player. No
  position is read, stored or shown
  beyond the seek itself, playback is
  not started or paused by the listener,
  and nothing is told to the sim. The
  step-521 pins and the port blob SHA
  moved with the enum, SEAM divergence
  recorded.
- Harness section 522
  (`tools/ProbeHarnessAudioStreamSeeking.kt`),
  13 checks; the fixed verify.sh list
  gained the file (contents edited
  only, invocation unchanged).

## Still owed

First run on a Quest: that a seeking
parcel audio stream stands SEEKING on
device and resumes PLAYING (or
BUFFERING) when the seek completes, are
device-run facts.
HOME/reload, Asset Blacklist and
downloads remain Joe's calls. DRM
preparation remains not taken.

## Landing

Step landed Dec 17, 2026: remote
d7f69ce5f85c3ac71e37f2d97f197042409443e7,
tree ad29d27421f60e4cb625d2bdb9763e981958f79e
verified local = remote, sync gate OK,
standing 422 on ref-create, patch_ref
200, head re-read separately. Verify:
the first run failed two checks — the
step-520 enum pin and the MUSIC row's
missing SEEKING word (the status line
whitelists its words) — with section
522's other 12 checks passing; the
re-run passed the harness (6219 total,
section 522's 13 checks included) and
the Android compile stage, then the
native stage stopped exit 127 — the NDK
r27c tree is gone from this VM (disk
cleanup; no download taken,
source-only). This step touches no
native code, so the stages covering it
passed; the native check is owed once
an NDK stands again.
UNVERIFIED-ON-DEVICE.
