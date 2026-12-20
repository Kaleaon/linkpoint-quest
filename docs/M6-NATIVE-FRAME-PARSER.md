# M6 step 552 — native frame parser non-finite numbers

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## The gap

Step 551 named the native frame views
parser's numbers. `parseNativeFrameViews`
(`NativeXrFrame.kt`) read every head /
view position, orientation and FOV
field through a bare `toDoubleOrNull`:

- The "NaN" / "Infinity" / "-Infinity"
  spellings parse successfully, so a
  non-finite pose or FOV entered as OK
  facts with the runtime's valid flags
  standing — the parser's own verdict
  claimed a frame nobody stood behind.
  (The stereo driver now refuses such
  values downstream, step 551, but
  other readers of the facts saw OK.)
- An overflowing exponent ("1e999")
  parses to Infinity, not to a parse
  failure, so it slipped the same way.
- A huge finite value past Float range
  (1e39) parsed as a finite Double and
  narrowed to Infinity in the Float
  consumers downstream.

The native fields are OpenXR floats
widened to Double (`xr_frame.h`) and
printed with `std::to_string`, so no
honest native side sends any of these:
they are wire values to refuse, not
poses to carry. (A native NaN/inf would
print lowercase "nan" / "inf", which
already failed to parse; the spelled
and overflow forms were the hole.)

## The change

Shell-owned only (`NativeXrFrame.kt`);
no trunk file touched, no SEAM entry
owed. `num()` now returns null — the
existing malformed path, whole frame
refused as ERROR with no views and the
field named in the reason — unless the
value is finite and inside Float range
(`±Float.MAX_VALUE`, boundary
inclusive). Ordinary values pass
through untouched, bit-for-bit; a
subnormal-tiny value and exactly
Float.MAX_VALUE still parse exactly.

## Verification

Harness section 606, 8 checks: NaN
spelling refused (head position and
orientation); Infinity spellings
refused (head orientation, view
position, view FOV); overflowing
exponents refused; finite past Float
range refused (1e39, ±3.5e38); garbage
tokens still refused (including the
lowercase native spellings); ordinary
frame bit-for-bit; Float-range
boundary exact (both signs, 1e30,
1e-320); one bad field refuses the
whole frame, named, no partial view.
7146 checks total.

## Still owed

First run on a Quest. Next named chunk:
the native sample parser's numbers
(`NativeXrSample` `num()` is the same
bare `toDoubleOrNull`, and the
controller trigger / grip fields read
through `toFloatOrNull`, which accepts
the same spellings and overflowing
exponents into parsed facts).
HOME/reload and Asset Blacklist only if
Joe wants them; DRM preparation not
taken.

## Landing

Remote a2792ecc9b616eb9260f602607137a0346edb292 (tree
6596453d933aa2ff8c1a3c7060623a5b6f5c71bf, verified local =
remote), sync gate OK, 422 standing, patch_ref 200.
Harness section 606, 8 checks, 7146 total; fixed verify.sh
harness PASS + Android compile passed, native exit 127
(NDK gone, standing). First verify run was killed by a
service restart during the Android compile (harness already
PASS, section 606 included); the rerun completed the same
way.
