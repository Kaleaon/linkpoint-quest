# M6 step 469 — audio stream error, retries when asked again

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Steps 466–468 stood the parcel audio
`StreamPlayer`'s ended, buffering and
seeking states. A fresh survey of the
same player found its error standing
forever: the error listener cleared
`prepared` and stood ERROR, a failed
open did the same, and the per-frame
plan only reopens on a new address —
`apply()` returns at once on an
unprepared player. So one transient
network error silenced the parcel
stream until the parcel or its address
changed, and toggling music off and on
— the wearer's one deliberate remedy,
the same gesture step 466 made replay
an ended stream — did nothing at all.

## What landed

- `xr/VrParcelMusic.kt` gains the pure
  rule beside step 468's:
  `audioStreamRetry(errored,
  wasWantPlaying, wantPlaying)` — play
  asked again after not asking, on an
  errored stream, is a deliberate retry;
  the want merely standing never
  retries, so the per-frame plan cannot
  hammer a dead address.
- `audio/StreamPlayer.kt` gains an
  `errored` flag, set by the error
  listener and by a failed open, cleared
  by release. `update()` reopens the
  same address once when the rule fires
  (never a blank one); the reopened
  stream stands PREPARING, then PLAYING
  when prepared under the standing want.
  No automatic retry, no backoff timer,
  no new status word — the MUSIC row
  already says COULD NOT PLAY — and
  nothing is told to the sim. The port
  blob SHA moved, SEAM divergence
  recorded.
- Harness section 523
  (`tools/ProbeHarnessAudioStreamErrorRetry.kt`),
  13 checks; the fixed verify.sh list
  gained the file (contents edited
  only, invocation unchanged).

## Still owed

First run on a Quest: that an errored
parcel audio stream stands COULD NOT
PLAY on device and that toggling music
off and on reopens it, are device-run
facts.
HOME/reload, Asset Blacklist and
downloads remain Joe's calls. DRM
preparation remains not taken.

## Landing

Step landed Dec 17, 2026: remote and
verify details recorded in the docs
follow-up commit.
UNVERIFIED-ON-DEVICE.
