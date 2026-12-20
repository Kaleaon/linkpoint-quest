# M6 step 553 — native sample parser non-finite numbers

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## The gap

Step 552 named the native sample
parser's numbers. `parseNativeSample`
(`NativeXrSample.kt`) read every gaze /
controller / hand / body pose field
through a bare `toDoubleOrNull`, and the
controller trigger / grip and thumbstick
fields through a bare `toFloatOrNull`:

- The "NaN" / "Infinity" / "-Infinity"
  spellings parse successfully, so a
  non-finite pose, trigger, grip or stick
  axis entered as OK facts with the
  runtime's valid flags standing — the
  parser's own verdict claimed a sample
  nobody stood behind. (Downstream
  conversions refuse some of these —
  steps 548/549 — but other readers of
  the facts saw OK, and the trigger /
  grip / stick floats had no such gate.)
- An overflowing exponent ("1e999", and
  "1e39" for the Float fields) parses to
  Infinity, not to a parse failure, so it
  slipped the same way.
- A huge finite Double past Float range
  (1e39) parsed as a finite Double and
  narrowed to Infinity in the Float
  consumers downstream.

The native fields are OpenXR floats
widened to Double (trigger / grip /
thumbstick stay Float) and printed with
`std::to_string`, so no honest native
side sends any of these: they are wire
values to refuse, not poses to carry.
(A native NaN/inf would print lowercase
"nan" / "inf", which already failed to
parse; the spelled and overflow forms
were the hole.) The survey also found
the thumbstick tail fields on the same
bare `toFloatOrNull` — same parser, same
hole, fixed with the rest.

## The change

Shell-owned only (`NativeXrSample.kt`);
no trunk file touched, no SEAM entry
owed. `num()` now returns null — the
existing malformed path, whole sample
refused as ERROR with every source
invalid and the field named in the
reason — unless the value is finite and
inside Float range (`±Float.MAX_VALUE`,
boundary inclusive). A new `fnum()`
applies the finiteness half to the
Float fields (a past-range exponent
already parses to Infinity there, so
finiteness is the whole check).
Ordinary values pass through untouched,
bit-for-bit; a subnormal-tiny value and
exactly Float.MAX_VALUE still parse
exactly.

## Verification

Harness section 607, 8 checks: NaN
spelling refused (gaze, hand joint,
body joint); Infinity spellings refused
(gaze orientation, wrist orientation,
body joint); overflowing exponents and
finite past Float range refused (1e999,
1e39, -3.5e38); non-finite trigger /
grip refused (spellings and 1e39);
non-finite thumbstick refused, tail
named; garbage tokens still refused
(including the lowercase native
spellings); ordinary sample bit-for-bit;
Float-range boundary exact (both signs,
1e-320, Float trigger boundary).
7154 checks total.

## Still owed

First run on a Quest. Next named chunk:
the native face parser's numbers
(`parseNativeFaceSample` reads its
weights and confidences through the
same bare `toFloatOrNull`, which accepts
the same spellings and overflowing
exponents into parsed facts).
HOME/reload and Asset Blacklist only if
Joe wants them; DRM preparation not
taken.

## Landing

Remote 30e7c1d3cb0718210675562c3dca665d40299e85 (tree
eacf94e2031e3fd0d3fc4f64b6177350bd24f0ce, verified local =
remote), sync gate OK, 422 standing, patch_ref 200.
Harness section 607, 8 checks, 7154 total; fixed verify.sh
harness PASS + Android compile passed, native exit 127
(NDK gone, standing).
