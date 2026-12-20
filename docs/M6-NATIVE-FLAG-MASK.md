# M6 step 557 — native flag/bitmask numbers

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## The gap

Step 556 named the remaining native
flag/bitmask fields. Surveying them,
every one took any Int:

- Head/view flags
  (`parseNativeFrameViews`,
  `NativeXrFrame.kt`): the JNI packs
  two booleans — bit0 position valid,
  bit1 orientation valid — so an honest
  value is 0..3.
- Hand-joint flags
  (`parseNativeSample`,
  `NativeXrSample.kt`): the same two
  booleans packed the same way, 0..3.
- Touch button mask (same parser): the
  native side packs three bits —
  primary / secondary / menu — so an
  honest value is 0..7.

A value outside the packed mask is wire
no honest native side sent, and the
dangerous one is -1: every bit set, so
it invented a valid head/view/joint
pose nobody stood behind, or every
button pressed at once (a phantom
primary press is a click / grab edge
downstream). Result codes are
legitimately negative and stay
untouched; the single-boolean flag
fields already compare against "1"
exactly, so they invent nothing.

## The change

Shell-owned only (the two parser files
above); no trunk file touched, no SEAM
entry owed. A flag/button value outside
its packed mask now refuses on each
parser's existing malformed path — an
ERROR frame with no views, an ERROR
sample with every source invalid, the
field named in the reason. Ordinary
values pass through untouched,
bit-for-bit; the mask boundaries (0 and
3 / 7) still parse; non-OK facts are
unchanged.

## Verification

Harness section 611, 8 checks: ordinary
flags/buttons bit-for-bit; negative
head flags refused; out-of-mask head
flags refused; view flags outside the
mask refused; hand-joint flags outside
the mask refused; button mask outside
the bits refused; mask boundaries exact;
non-OK facts unchanged with result codes
staying negative. 7186 checks total.

## Still owed

First run on a Quest. Next: the next M6
survey (the native int/long candidates
are now done through result codes, which
are legitimately negative). HOME/reload
and Asset Blacklist only if Joe wants
them; DRM preparation not taken.

## Landing

Remote 6cac8e84539418026fc8a33754f5409f1ad37798 (tree
8ec8a3550ceb929920f320d84c6a6c20624e4279, verified local =
remote), sync gate OK, 422 standing, patch_ref 200.
Harness section 611, 8 checks, 7186 total; fixed verify.sh
harness PASS (611 included, no FAIL) + Android compile
passed, native exit 127 (NDK gone, standing). One earlier
run failed only the new non-OK check (3-field arrays where
both parsers require at least 4; fixed), and one re-run was
SIGTERM-killed mid-harness.
