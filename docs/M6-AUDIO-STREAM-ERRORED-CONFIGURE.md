# M6 step 477 — audio stream errored configure

UNVERIFIED-ON-DEVICE.

## Survey

Steps 466–476 gated the parcel audio
player's listeners, apply path and
open failure, but survey found
`update()`'s own per-frame touch
ungated. Step 470 stopped `apply()`
starting or pausing a dead player,
yet the error listener retains the
player — the address stands for step
469's deliberate retry — so every
frame after an error still set
`isLooping` and `setVolume` on a
player standing in MediaPlayer's
Error state, where only reset and
release are valid. An
IllegalStateException there is
uncaught in the parcel player's
per-frame apply, crashing the frame
instead of standing ERROR until the
wearer asks again.

## What landed

- `xr/VrParcelMusic.kt`: the pure
  rule `audioStreamMayConfigure` —
  loop and volume configure only
  while the stream is unerrored.
- `audio/StreamPlayer.kt`:
  `update()` gates its loop/volume
  touch on the rule. A preparing
  stream still configures, so its
  loop stands before it can
  complete; the retry and the new
  address both reopen before the
  gate in the same `update()`, so
  the fresh player is configured and
  no change is lost. No new status
  word, nothing told to the sim.
  The port blob SHA moved, SEAM
  divergence recorded.
- Harness section 531
  (`tools/ProbeHarnessAudioStreamErroredConfigure.kt`),
  13 checks; the fixed verify.sh
  list gained the file (contents
  edited only, invocation
  unchanged).

## Still owed

First run on a Quest: that a failed
parcel stream stands COULD NOT PLAY
quietly across frames until the
deliberate retry is a device-run
fact. HOME/reload, Asset Blacklist
and downloads remain Joe's calls.
DRM preparation remains not taken.
