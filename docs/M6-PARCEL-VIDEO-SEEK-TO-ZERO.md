# M6 step 482 — parcel video seek to zero

UNVERIFIED-ON-DEVICE.

## Survey

Step 481 let the parcel audio seek
to zero and named its twin: the
parcel-video seek in
`ViewerSession.applyParcelMedia`
still required a commanded time
past zero. The command table
clamps a TIME command at zero —
zero is a legitimate target, the
start of the media — and STOP
resets the playback time to zero.
So a TIME to the start, or a STOP
after a nonzero TIME, asked for a
rewind that never reached the
decoder, yet the seek clock still
advanced to zero, so the position
was never re-asked: the video
played on (or resumed on the next
PLAY) from where it stood instead
of from the beginning, out of step
with the parcel until a new
nonzero time was commanded.

## What landed

- `session/ParcelMediaVideo.kt`:
  the pure `parcelVideoSeekDue`
  rule, step 481's audio rule for
  the video caller. A nonzero time
  is due when distinct from the
  last asked, as before; zero is
  due only on the same stream
  (same address) whose clock last
  stood nonzero — the stream that
  was asked away from the start is
  the one that must be asked back.
  A fresh stream already stands at
  zero (clock NaN, or a new
  address), and zero asked twice
  is asked once, so those still
  seek nothing. Negative and NaN
  times are never due.
- `session/ViewerSession.kt`:
  `applyParcelMedia` asks the pure
  rule instead of the past-zero
  gate, and the seek clock now
  carries the address it was asked
  of (`parcelLastSeekUrl`, held
  only to compare, never logged;
  cleared with the feed). The
  emitted zero seek rides the
  existing paths unchanged: a live
  decoder takes `Seek(0)`, and a
  decoder not yet started takes it
  as the pending seek, replacing a
  held nonzero time in
  `previousTime` so its Start
  begins at the beginning. No
  vendored file touched, so no
  SEAM divergence.
- Harness section 536
  (`tools/ProbeHarnessParcelVideoSeekToZero.kt`),
  13 checks; the fixed verify.sh
  list gained the file (contents
  edited only, invocation
  unchanged).

## Still owed

First run on a Quest: that a TIME
to zero, or STOP then PLAY after a
nonzero TIME, lands the parcel
video back at the beginning is a
device-run fact. A STOP after
playing from zero with no TIME
ever commanded still resumes
where it stood — the clock never
left zero, so no rewind is
distinguishable from standing at
the start; that wants a
state-transition carry, its own
step (the same remainder step 481
named for audio). The video seek
also still freezes its clock only
while no candidate stands, so a
returning stream at an unchanged
time is not re-asked — the
silenced/reopened twins steps
479–480 closed for audio remain
open here. HOME/reload, Asset
Blacklist and downloads remain
Joe's calls. DRM preparation
remains not taken.

## Landing

Step landed Dec 18, 2026: remote
bf82b1ea60ec0cdef97fcfa9491a848135e9001f,
tree 094f76aaa5add2c5dd2d7c8f91c7a34751753e50 verified
local = remote, sync gate OK,
standing 422 on ref-create, patch_ref
200, head re-read separately. Verify:
one run of the fixed verify.sh passed
the harness (6401 total, section 536's
13 checks included) and the Android
compile stage, then the native stage
stopped exit 127 — the NDK r27c tree
is gone from this VM (disk cleanup;
no download taken, source-only). This
step touches no native code, so the
stages covering it passed; the native
check is owed once an NDK stands
again. UNVERIFIED-ON-DEVICE.
