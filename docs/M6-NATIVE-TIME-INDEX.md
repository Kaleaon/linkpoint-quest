# M6 step 556 — native time/index numbers

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## The gap

Step 555 named the remaining native
int/long candidates: frame-wait display
time/period, acquire image indices, and
sample/face timestamps. Surveying those
parsers, every one of them parsed a
negative value into OK facts:

- `parseNativeFrameWait`
  (`NativeXrFrame.kt`): a negative
  predicted display time or period stood
  on an OK wait. Downstream did not save
  it: the frame loop hands the time to
  `locateViews`, capture/face sampling
  and Filament, and `StereoFrame` even
  requires it `>= 0` — a negative would
  throw mid-frame rather than degrade.
- `parseNativeSwapchainCall` /
  `parseNativeQuadCall`
  (`NativeXrSwapchain.kt` /
  `NativeXrQuad.kt`): a negative image
  index stood on an OK acquire, on its
  way to the copy step / quad layer.
- `parseNativeSample` /
  `parseNativeFaceSample`
  (`NativeXrSample.kt` /
  `NativeXrFace.kt`): a negative
  timestamp stood on an OK sample.

No honest native side sends any of
these: `XrTime` is a monotonic
nanosecond clock, the display period is
a duration, the timestamps echo the
frame's display time, and an image index
is a runtime `uint32` the JNI prints as
`""` when there is none. Zero stays
legal everywhere it already was: it is
the documented "none" for the times and
timestamps, and image 0 is a real image.

## The change

Shell-owned only (the five parser files
above); no trunk file touched, no SEAM
entry owed. A negative value on an OK
fact now refuses on each parser's
existing malformed path — loader-missing
wait facts with zeroed times, a failed
swapchain/quad call with no index, an
ERROR sample with every source invalid,
the field named in the reason where the
parser already named it. Ordinary values
pass through untouched, bit-for-bit;
zero and the Long/Int ceilings still
parse; non-OK facts (ERROR reason/code,
the null index of wait/release/destroy)
are unchanged.

## Verification

Harness section 610, 8 checks: ordinary
times/indices/timestamps bit-for-bit;
negative display time refused; negative
display period refused; negative
swapchain index refused; negative quad
index refused; negative sample
timestamp refused; negative face
timestamp refused; boundary exact (zero
and Long/Int ceilings parse, non-OK
facts unchanged). 7178 checks total.

## Still owed

First run on a Quest. Next: the next M6
survey (native flag/bitmask fields —
head/view flags, hand-joint flags,
button mask are the remaining unbounded
int candidates; result codes are
legitimately negative). HOME/reload and
Asset Blacklist only if Joe wants them;
DRM preparation not taken.

## Landing

Remote 1112d749d7f53421d94aa9893c92d85987eb22ac (tree
edd437361a38a7e7540c8d65b863177fa65d74f0, verified local =
remote), sync gate OK, 422 standing, patch_ref 200.
Harness section 610, 8 checks, 7178 total; fixed verify.sh
single run harness PASS (610 included, no FAIL) + Android
compile passed, native exit 127 (NDK gone, standing).
