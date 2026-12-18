# M6 step 467 — audio stream buffering, stands

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Step 466 stood the parcel audio
`StreamPlayer`'s ended stream. A fresh
survey of the same player found its info
listener absent entirely — prepared,
completion and error were the only
listeners standing — so a buffering
stall, the platform pausing playback to
refill, was never heard: the status
stood PLAYING through silence, the
MUSIC row said PLAYING, and the
per-frame apply could `start()` against
the stall and flip the word straight
back. The VIDEO decoder got its
buffering report at step 457; the audio
stream never did. That is a
standing-state bug, not only a missing
report.

## What landed

- `xr/VrParcelMusic.kt` gains the pure
  rule beside step 466's:
  `AudioStreamBuffering`
  (STALLS / RESUMES / IGNORED) and
  `audioStreamBuffering(started,
  wantPlaying, ended)` — a stall stands
  only on a stream wanted playing and
  not ended, its end resumes only that
  same stream, every other info call is
  ignored. The MUSIC row's status line
  gains the BUFFERING word.
- `audio/StreamPlayer.kt` gains
  `StreamStatus.BUFFERING`, a per-player
  `buffering` flag, and the info
  listener (javap android-37,
  `MEDIA_INFO_BUFFERING_START/END`
  predate minSdk 29, no gate): only the
  two buffering codes are heard, every
  other info call returns unhandled, and
  no code, percent or address is read,
  stored or shown beyond the stall
  itself. `apply()` gates its one
  `start()` on `!buffering`, so the
  per-frame plan cannot restart against
  the stall; unwanting a stalled stream
  pauses it and clears the stall;
  completion, error, a new address or
  release clear it with the player.
  Playback is not started, paused or
  seeked by the stall itself, and
  nothing is told to the sim. The
  step-520 enum pin and the port blob
  SHA moved with the enum, SEAM
  divergence recorded.
- Harness section 521
  (`tools/ProbeHarnessAudioStreamBuffering.kt`),
  13 checks; the fixed verify.sh list
  gained the file (contents edited
  only, invocation unchanged).

## Still owed

First run on a Quest: that a stalling
parcel audio stream stands BUFFERING on
device and resumes PLAYING when the
stall ends, are device-run facts.
HOME/reload, Asset Blacklist and
downloads remain Joe's calls. DRM
preparation remains not taken.

## Landing

Step landed Dec 17, 2026: remote
c1d12e40832480024759127bfc5df04358b42618,
tree a65aad7c3ca726096673276b668c9550cf6f56aa
verified local = remote, sync gate OK,
standing 422 on ref-create, patch_ref
200, head re-read separately. Verify:
the first run failed one check — the
new section's own listener count,
which also matched the labelled
return — with section 521's other 12
checks passing; the re-run passed the
harness (6206 total, section 521's 13
checks included) and the Android
compile stage, then the native stage
stopped exit 127 — the NDK r27c tree
is gone from this VM (disk cleanup; no
download taken, source-only). This
step touches no native code, so the
stages covering it passed; the native
check is owed once an NDK stands
again. UNVERIFIED-ON-DEVICE.
