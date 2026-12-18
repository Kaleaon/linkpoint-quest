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
