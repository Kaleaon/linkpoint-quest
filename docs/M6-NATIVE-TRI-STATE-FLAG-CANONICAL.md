# M6 step 583 — native tri-state flags refuse non-canonical forms

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `3aa1e3d9e457a0fcc3dc4d5c6b927af0a27df4ba`
(local `967da3c1c6b84f7b6ec1e9db153585741df4ceca`,
tree `4ab10759d52e5ba821644efaf4ce76e2e317bdc4`
verified local = remote).

## The gap

Step 582 made the native JNI wire's
two-valued flags exact-or-malformed and
left its tri-state capture flags
documented-unknown. That remainder is
resolvable from the native source:
every capture flag the C++ side sends
is exactly `"1"`, `"0"`, or `""`
(unknown / not attempted) — session
attach's eight fields via
`flag_string(known, value)`, sample
create's four via
`created_flag(enabled, created)`, face
create's two via its enabled/created
forms. But the Kotlin parsers read
anything else as null too, so `"2"`,
`"true"`, `" 1"`, or `"01"` silently
aliased the documented unknown: an
unreported eye/hand/body/face capture
capability, instead of the malformed
result every other garbage field
produces.

## The fix

Shared `parseNativeTriStateFlagOrNull`
(`NativeWireNumbers.kt`, beside steps
580–582): `"1"` / `"0"` / `""` wrapped
in `NativeTriStateFlag` (so unknown, a
real value, stays distinct from
malformed), anything else null, and
each site routes null to its existing
malformed path — attach to its
loader-missing malformed facts, sample
and face create to their malformed
error facts. Canonical flags, unknown
included, pass bit-for-bit.

The two harness fixtures that spelled
garbage flags (`"maybe"` / `"yes"`) now
spell the `""` unknown the native side
actually sends, keeping their original
garbage-code / empty-flag intent.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Two-valued flags: step 582.
- Packed flag masks: step 557
  range-checked.
- Stored booleans: strict parsers.

## Verification

Harness section 637, 8 checks, 7394
total; `verify.sh` list updated
(the harness file joins the compile
line). Whole `verify.sh`: harness
PASS, Android compile passed,
native 127 (NDK gone).
