# M6 step 561 — native pixel count

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## The gap

Step 560 named this survey: the wrapping
shape in the two native pixel-buffer
checks.

- `NativeXrCopy.copy` sized its guard in
  Int: `pixels.capacity() < width *
  height * 4`. A 65536×65536 extent wraps
  to zero bytes, so a short direct buffer
  passed to the native upload; the first
  extent past Int.MAX_VALUE bytes
  (536870912×1) wrapped negative and any
  buffer passed. The refusal reason
  printed the wrapped need too.
- `NativeXrQuad.acquireFilledImageWithPixels`
  computed `expected = width * height *
  4` in Int. A created 65536×65536 quad
  expected zero bytes, so an empty buffer
  passed to the native upload; past
  Int.MAX_VALUE bytes the expectation
  wrapped negative and no buffer could
  ever match the true size.

Both extents are caller- or
runtime-reported, so neither guard could
trust them to stay small.

## The change

Shell-owned only (the two native wrapper
files); no trunk file touched, no SEAM
entry owed. Both byte counts are Long
now and refuse on the existing ERROR
paths with the true byte count in the
reason; no native call is made for a
refused buffer. Ordinary extents —
exact-fit and larger copy buffers, the
exact quad buffer, off-by-one refusals,
and the negative-index / non-positive /
non-direct / uncreated guards — are
bit-for-bit. The boundary is exact:
536870911×1 (2147483644 bytes, the
largest multiple-of-4 count fitting Int)
and 536870912×1 (2147483648 bytes, the
first past it) both name their true
counts.

## Verification

Harness section 615, 8 checks: ordinary
copy exact and larger buffers pass;
wrapping 65536×65536 copy refused with
no native call; copy first extent past
Int.MAX_VALUE bytes refused; copy
largest Int-fitting byte count exact;
ordinary quad exact passes with
off-by-one refusing; wrapping
65536×65536 quad empty buffer refused;
quad byte-count boundary exact both
sides; copy and quad guards unchanged.
Also added the new harness file to
verify.sh's explicit list.

## Still owed

First run on a Quest. Next: the next
M6 survey (the panel pixel allocations
— 56 `ByteArray(width * height * 4)`
sites — carry the same Int shape where
the extent is not a fixed constant).
HOME/reload and Asset Blacklist only if
Joe wants them; DRM preparation not
taken.

## Landing

Remote 6ec9701554ec1ecb993bd52939522297243f9e29 (tree
69e3b582b7325d234ab4a4f543e5145bff486501, verified local =
remote), sync gate OK, 422 standing, patch_ref 200.
Harness section 615, 8 checks, 7218 total; fixed verify.sh
single run harness PASS (615 included, no FAIL) + Android
compile passed, native exit 127 (NDK gone, standing).
