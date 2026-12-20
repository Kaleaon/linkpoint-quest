# M6 step 559 — media frame pack size

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## The gap

The native-parser survey (steps
552-558) closed the JNI wire; the next
M6 survey found the same wrapping shape
in the shell's media frame packers
(`MediaFramePack.kt`, step 409). Both
packers sized their output in Int
arithmetic, and their contract is to
refuse a shape that cannot stand with
null:

- `packArgbMediaFrame` checked
  `pixels.size < width * height` and
  allocated `width * height * 4`. In
  Int, 65536 x 65536 wraps to zero
  pixels — an empty pixel array passed
  the short-array check, the loop ran
  zero times, and an empty rgba shipped
  under a 65536 x 65536 dirty rect (the
  vendored `MediaFrame.isValid` repeats
  the same Int multiplication, so it
  read that frame as valid). Past
  Int.MAX_VALUE / 4 pixels the byte
  count wrapped negative and the
  allocation threw instead of refusing.
- `packYuv420MediaFrame` allocated the
  same wrapping byte count; its
  plane-fit check computed the
  last-sample offset in Int, so a
  rowStride near Int.MAX_VALUE wrapped
  the offset negative, the fit passed,
  and the packing loop indexed past the
  plane — a crash, not a refusal. The
  chroma halving `(width + 1) / 2` also
  wrapped negative at Int.MAX_VALUE.

## The change

Shell-owned only (the one packer
file); no trunk file touched, no SEAM
entry owed. All size arithmetic is
Long now: a shared pixel-count guard
refuses a count whose RGBA8 byte count
cannot stand in an Int, the plane-fit
offset is Long (with the true offset
inside the bytes, every index the loop
forms is bounded by it and fits Int),
and chroma halving is `width / 2 +
width % 2`. Oversize and wrapping
shapes refuse with null on the existing
path; ordinary ARGB and YUV frames pack
bit-for-bit, odd dimensions still share
edge chroma, and the short / oversize /
non-positive refusals are unchanged.

## Verification

Harness section 613, 8 checks: ordinary
ARGB bit-for-bit; wrapping 65536x65536
refused; byte-count boundary (2^29
pixels) refused both packers; short,
oversize and non-positive refused with
the 1x1 exact fit standing; ordinary
YUV bit-for-bit; wrapping plane stride
refused with no crash; huge dimensions
refused with no crash; odd dimensions
share edge chroma. 7202 checks total.
Also added the new harness file to
verify.sh's explicit list.

## Still owed

First run on a Quest. Next: the next
M6 survey. HOME/reload and Asset
Blacklist only if Joe wants them; DRM
preparation not taken.

## Landing

Remote 4bc1d62b58ac829298d6344f6fbf04ec944816a4 (tree
f34a530ad8075a4c0d2e3b7a784082e012a60478, verified local =
remote), sync gate OK, 422 standing, patch_ref 200.
Harness section 613, 8 checks, 7202 total; fixed verify.sh
run 1 failed only on a new-check compile error (a Byte
literal, fixed), run 2 harness reached section 613 all
passing with the only FAIL an unrelated kick
mid-handshake timing flake, run 3 harness PASS +
Android compile passed, native exit 127 (NDK gone,
standing).
