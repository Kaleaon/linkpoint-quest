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

## Landing

Step landed Dec 18, 2026: remote
8252c5bfcdf27a33556ff31f9f33cabc34168f45,
tree 3d97cda3064bf3c82404962101bb8d0a68f3e917 verified
local = remote, sync gate OK,
standing 422 on ref-create, patch_ref
200, head re-read separately. Verify:
one run of the fixed verify.sh passed
the harness (6336 total, section 531's
13 checks included) and the Android
compile stage, then the native stage
stopped exit 127 — the NDK r27c tree
is gone from this VM (disk cleanup;
no download taken, source-only). This
step touches no native code, so the
stages covering it passed; the native
check is owed once an NDK stands
again.
UNVERIFIED-ON-DEVICE.
