# M6 step 478 — audio stream seek before prepared

UNVERIFIED-ON-DEVICE.

## Survey

Steps 466–477 gated the parcel audio
player's listeners, apply path, open
failure and per-frame configure, but
survey found `seekTo()` gated whole
on `prepared`: a seek asked while
the stream still prepares was
discarded. That is the normal case,
not an edge — joining a parcel whose
media already stands partway
through, the same frame's `update()`
has just opened the address, so the
player is PREPARING when the plan's
seek arrives. And the plan asks each
position only once:
`parcelMusicPlan` emits a seek per
distinct playback time and advances
its seek clock whether or not the
player could honour it, so the
dropped position was never asked
again and the media played from the
start, out of step with the parcel,
until the simulator commanded a new
time. The same drop met a seek
asked of an errored stream awaiting
step 469's deliberate retry.

## What landed

- `xr/VrParcelMusic.kt`: the pure
  rule `audioStreamSeekRequest` — a
  seek on a prepared stream goes
  now; on a stream that stands but
  is not prepared (preparing, or
  errored with its address retained)
  it is held; with no stream
  standing it is dropped, so a stale
  position can never land on the
  next address.
- `audio/StreamPlayer.kt`: the held
  seek stands in `pendingSeekMs`,
  latest wins, clamped like a live
  seek. The prepared listener issues
  it through the same seeking /
  pending word steps 468/471/473
  stand, before `apply()`, which
  cannot start against the standing
  seek; the next frame's plan starts
  playback once the seek completes.
  `release()` clears the held seek
  with the stream, and step 469's
  retry restores it across its
  reopen, so a position asked of an
  errored stream lands when the
  retried stream prepares. No new
  status word, nothing told to the
  sim. The port blob SHA moved, SEAM
  divergence recorded; the stale
  prepared-listener pin in section
  529 moved with the listener.
- Harness section 532
  (`tools/ProbeHarnessAudioStreamSeekBeforePrepared.kt`),
  13 checks; the fixed verify.sh
  list gained the file (contents
  edited only, invocation
  unchanged).

## Still owed

First run on a Quest: that joining
a parcel mid-media lands the audio
at the parcel's position once the
stream prepares is a device-run
fact. HOME/reload, Asset Blacklist
and downloads remain Joe's calls.
DRM preparation remains not taken.

## Landing

Step landed Dec 18, 2026: remote
c0113aa8d9fba7b15122476d10a0aaacb3b5cf84,
tree 2c34d21a65240afe8d3e662915070244d9c1d330 verified
local = remote, sync gate OK,
standing 422 on ref-create, patch_ref
200, head re-read separately. Written
and locally committed by the prior run
(17e81ba); this run reviewed, verified
and landed it. Verify: one run of the
fixed verify.sh passed the harness
(6349 total, section 532's 13 checks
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
