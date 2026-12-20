# M6 step 581 — native floats refuse non-canonical forms

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `c00942f3364a1c1a57291e096deebb74816cff8b`
(local `146196dff39a6b3eec8874241aaabdd7e7c22308`,
tree `cf0c78ab12e7d73186deb60a72f493e132510acf`
verified local = remote).

## The gap

Step 580 made the native JNI wire's
integers exact-or-absent and left its
floats as finite/range-checked only
(steps 552–554). The float fields are
ours to name the same way: every one
the C++ side sends is built with
`std::to_string`, which for a float is
the `%f` form — an optional minus, an
integer part with no leading zeros
(`"0"` itself excepted), a point, and
exactly six fraction digits:
`"0.500000"`, `"-0.032000"`, and
`"-0.000000"` for a negative zero or a
tiny negative that rounds to it.

The frame / sample / face parsers read
them back with `toDoubleOrNull()` /
`toFloatOrNull()`, which also accept
`"0.5"`, `"1"`, `"+1.000000"`,
`".500000"`, `"1e0"`, hex floats,
`"1.0f"`, and padded whitespace. A
field in any of those spellings is
wire no honest native side sent, yet
it aliased a real value: a head pose,
a trigger, a face weight. Every site
already treats a null parse as
malformed — the alias simply never
reached that path.

## The fix

Shared `parseNativeDoubleOrNull` /
`parseNativeFloatOrNull`
(`NativeWireNumbers.kt`, beside step
580's integer pair): the field must
match the `%f` shape exactly, else
null. The four float sites (frame
views, sample pose + trigger/grip/
stick, face weights + confidences)
ride it, and their finite /
Float-range checks stand behind it —
a canonical-shaped field with a huge
integer part still parses to Infinity
and is refused there. Canonical
fields pass bit-for-bit, negative
zero included.

The harness fixtures that spelled
native floats in shorthand (`"0.0"`,
`"-0.032"`, weights via
`Float.toString()`) now spell the
wire form, so the fixtures match what
the native side actually sends.

Shell-owned only; no trunk change, so
no SEAM entry is owed.

## Safe, left

- Grid wire / login / user-typed
  numbers: not this wire's to name.
- Stored numbers: step 579.
- Native integers: step 580.

## Verification

Harness section 635, 8 checks, 7378
total; `verify.sh` list updated (the
harness file joins the compile line).
