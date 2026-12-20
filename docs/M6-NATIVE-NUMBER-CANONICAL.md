# M6 step 580 — native integers refuse non-canonical forms

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `37f462d123731ca3e53336f47411ab376bb25bf4`
(local `8f3fe55878fb72d00c200202cee81bd0b824c92a`,
tree `bd2d618f2974ae129fec5647997952aedb616690`
verified local = remote).

## The gap

Step 579 made the on-device stores'
numbers exact-or-absent and left wire
numbers as "not this store's to name".
The native JNI wire is ours to name:
every integer field the C++ side sends
is built with `std::to_string` — the
canonical decimal form, no sign on a
positive, no leading zeros, `"-0"`
never, ASCII digits only — but the ten
`NativeXr*` parsers read them back with
`toIntOrNull()` / `toLongOrNull()`,
which also accept `"+5"`, `"007"`,
`"-0"`, and non-ASCII decimal digits
(the platform parser goes through
`Character.digit`).

A field in any of those spellings is
wire no honest native side sent, yet it
aliased a real value: a view count, a
display timestamp, a swapchain format,
an engine pointer, a flag mask, or a
result code. Every parser already
treats a null parse as malformed (or,
for the optional result-code fields, as
no code) — the alias simply never
reached that path.

## The fix

Shared `parseNativeIntOrNull` /
`parseNativeLongOrNull`
(`NativeWireNumbers.kt`): the parsed
value's `toString()` must equal the
field exactly, else null. All 55 sites
across the probe, session, swapchain,
copy, frame, quad, sample, face, and
Filament platform/engine parsers ride
it. The empty field still reads null,
so the optional result-code sites keep
their shape with no `ifEmpty` wrapper.
Canonical fields — zero, negatives, the
Int/Long extremes — pass bit-for-bit.

Shell-owned only; no trunk change, so
no SEAM entry is owed.

## Safe, left

- Native float fields: finite- and
  range-checked since steps 552–554;
  their spelling is the runtime's float
  (`std::to_string` prints six decimals),
  not an integer's canonical form.
- Grid wire / login / user-typed
  numbers: not this wire's to name.
- Stored numbers: step 579.

## Verification

Harness section 634, 8 checks, 7370
total; `verify.sh` list updated (the
helper joins the pure list, the harness
file joins the compile line).
