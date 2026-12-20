# M6 step 554 — native face parser non-finite numbers

UNVERIFIED-ON-DEVICE until a real Quest Pro runs it.

## The gap

Step 553 named the native face parser's
numbers. `parseNativeFaceSample`
(`NativeXrFace.kt`) read its 70 weights
and 2 confidences through a bare
`toFloatOrNull`:

- The "NaN" / "Infinity" / "-Infinity"
  spellings parse successfully, so a
  non-finite weight or confidence entered
  as OK facts with the runtime's valid
  flag standing.
- An overflowing exponent ("1e39",
  "1e999") parses to Infinity, not to a
  parse failure, so it slipped the same
  way.
- Downstream did not save it: a NaN
  weight survives the 0..1 clamp in
  `FaceWeights.fromRaw` (clamp of NaN is
  NaN) and poisons the sampler's
  smoothing state for every later frame;
  an Infinity weight or confidence
  clamps to an invented maximum, and
  confidences are copied to the drive
  unclamped.

The native fields are OpenXR floats
printed with `std::to_string`, so no
honest native side sends any of these:
they are wire values to refuse, not a
face to carry. (A native NaN/inf would
print lowercase "nan" / "inf", which
already failed to parse; the spelled
and overflow forms were the hole.) This
was the last bare float parser on the
native wire — frame (552) and sample
(553) went before it; the remaining
native parsers read ints/longs only.

## The change

Shell-owned only (`NativeXrFace.kt`);
no trunk file touched, no SEAM entry
owed. A new `fnum()` returns null —
the existing malformed path, whole
sample refused as ERROR with an invalid
face, zero weights/confidences, and the
field named in the reason — unless the
value is finite. Ordinary values pass
through untouched, bit-for-bit; finite
out-of-range values still parse and
clamp downstream as before; exactly
Float.MAX_VALUE (both signs) and the
smallest subnormal still parse exactly.

## Verification

Harness section 608, 8 checks: NaN
spelling refused (first/middle/last
weight); Infinity spellings refused;
overflowing exponents refused (1e39,
-1e999); non-finite confidences
refused, field named; garbage tokens
still refused (including the lowercase
native spellings); ordinary sample
bit-for-bit; finite out-of-range still
parses for the downstream clamp;
Float-range boundary exact.
7162 checks total.

## Still owed

First run on a Quest Pro. Next: the
next M6 survey (the native float
parsers are done through this step).
HOME/reload and Asset Blacklist only if
Joe wants them; DRM preparation not
taken.

## Landing

Remote 920d66e211601991999ea0610a18f7655517a48d (tree
648233161c46ce4c25eda8543e7e8ad98d9f9ea8, verified local =
remote), sync gate OK, 422 standing, patch_ref 200.
Harness section 608, 8 checks, 7162 total; fixed verify.sh
harness PASS + Android compile passed, native exit 127
(NDK gone, standing).
