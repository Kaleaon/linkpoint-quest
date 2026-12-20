# M6 step 582 — native flags refuse non-canonical forms

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `6c439f088b713ac58d183a296943482fd14f741c`
(local `90551d80f54dd9df5704dc6c6c6f5aec1fa11289`,
tree `b0a0d94fbd777eab3e5cab7486fb17bf0ce50cf1`
verified local = remote).

## The gap

Steps 580–581 made the native JNI
wire's integers and floats
exact-or-absent and left its flags.
Every two-valued flag field the C++
side sends is exactly `"1"` or `"0"`
(the JNI `flag_string` / ternary
form), but the probe / frame /
sample parsers read them as
`field == "1"`, so `"2"`, `"true"`,
`""`, `" 1"`, or `"0.000000"`
silently aliased false: a real
not-render (`shouldRender`), an
invalid gaze / controller / hand /
body pose (the sample validity
flags), or an unknown extension
list (`extensionsKnown`, with the
extension list beside it still
parsed) — instead of the malformed
result every other garbage field
produces. The face sample's valid
flag already refused this way.

## The fix

Shared `parseNativeFlagOrNull`
(`NativeWireNumbers.kt`, beside
steps 580–581): `"1"` / `"0"` or
null, and each site routes null to
its existing malformed path — probe
and frame wait to their
loader-missing malformed facts, the
sample to its malformed error facts
(pose / hand / body-joint / body
validity all propagate). Canonical
flags pass bit-for-bit.

The harness fixtures that left the
body-joint validity flags at the
float shorthand `"0.000000"` now
spell `"0"`, what the native side
actually sends.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Tri-state capture flags (`"1"` /
  `"0"` / `""` = unknown; session
  attach + sample/face create):
  documented shape, anything else
  reads as unknown, never a guessed
  boolean.
- Packed flag masks: step 557
  range-checked.
- Stored booleans: strict parsers.

## Verification

Harness section 636, 8 checks, 7386
total; `verify.sh` list updated
(the harness file joins the compile
line). Whole `verify.sh`: harness
PASS, Android compile passed,
native 127 (NDK gone).
