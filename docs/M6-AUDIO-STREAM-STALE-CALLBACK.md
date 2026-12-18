# M6 step 475 — audio stream stale callback ignored

UNVERIFIED-ON-DEVICE.

## Survey

Steps 466–474 gated each of the
parcel audio player's listeners on
the stream's own state — ended,
buffering, seeking, errored,
prepared — but none on which player
called. `open()` registers all five
listeners (prepared, completion,
error, seek-complete, info) on a
fresh `MediaPlayer`, and every one
writes the shared `prepared` /
`ended` / `buffering` / `seeking` /
`errored` flags and the status word.
A new address and step 469's error
retry both `release()` the old
player and `open()` a new one, and
stop releases to none — so a
callback already queued from the
replaced player could land on its
successor. A stale prepared set
`prepared` before the new stream was
ready, so apply started an
unprepared player and step 470's
catch errored the new stream; a
stale error stood ERROR and
`errored` over a healthy PREPARING,
waiting behind a retry nobody asked
for; a stale completion stood
ENDED; stale seek-complete and info
flipped the word over the new
stream's own state.

## What landed

- `xr/VrParcelMusic.kt`: the pure
  rule `audioStreamCallbackStands` —
  a callback stands only from the
  player still current; every other
  player's callback is ignored
  whole. Nothing is read from the
  stale call beyond its identity.
- `audio/StreamPlayer.kt`: a
  `callbackStands(m)` helper asks
  the rule of `player === m`, and
  all five listeners guard on it —
  prepared, completion and error
  wrap their bodies, seek-complete
  and info return early (the stale
  error and info calls still return
  true, consumed exactly as a
  current one is; the non-buffering
  info return of false stands). The
  listeners are registered before
  `player = m` stands, but they
  deliver on the main thread's queue
  after `open()` returns, by which
  time the current player is the one
  that registered them. No new
  status word, nothing told to the
  sim. The port blob SHA moved, SEAM
  divergence recorded.
- Harness section 529
  (`tools/ProbeHarnessAudioStreamStaleCallback.kt`),
  13 checks; the section 525
  seek-complete guard pin moved; the
  fixed verify.sh list gained the
  file (contents edited only,
  invocation unchanged).

## Still owed

First run on a Quest: that a queued
callback from a replaced player is
in fact dropped on device, and a
stream replaced mid-prepare reads
LOADING STREAM... through to its
own prepared, are device-run facts.
HOME/reload, Asset Blacklist and
downloads remain Joe's calls. DRM
preparation remains not taken.

## Landing

Step landed Dec 17, 2026: remote
256d46bed301b29daa266ca8bf9241092238719b,
tree dc7bcd14e16fe7932847e188ecb047e999337af7 verified
local = remote, sync gate OK,
standing 422 on ref-create, patch_ref
200, head re-read separately. Verify:
one run of the fixed verify.sh passed
the harness (6310 total, section 529's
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
