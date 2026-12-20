# M6 step 566 — wire long parsers

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## The gap

Step 565 named the remaining shell
`Number.toLong()` sites: group powers
and the region handle. `Number.toLong()`
saturates rather than refusing:

- Group members: a `powers` or
  `default_powers` real of 2^63 (or
  anything past the Long range) read as
  Long.MAX_VALUE — every power bit set —
  a fractional real dropped its
  fraction, and NaN became 0.
- TeleportFinish: a `RegionHandle` real
  past the Long range saturated to
  Long.MAX_VALUE, a handle naming no
  region the event sent; fractional and
  NaN handles read as a truncated value
  or 0.
- The survey's other Double/Float
  `.toLong()` sites: the event/place
  teleport tile math. A global position
  at or past 2^32 m packs region meters
  that no longer fit the handle's
  32-bit half, so the shift/OR aliased
  another region; far past it,
  `Double.toLong()` / `Float.toInt()`
  saturated outright and the local
  remainder was nonsense.

Left standing as genuinely safe: Int
widenings (exact), the StereoFrame
budget fraction (a bounded constant,
13,888,889 ns × 0.75), and the external
ledger's `String.toLong()` inside its
drop-the-line try/catch (overflow
throws, the row drops, never aliases).
Vendored trunk files were not touched.

## The change

Shell-owned only; no trunk file touched,
no SEAM entry owed. `wireLongOrNull`
(VrEventQueue.kt, beside step 565's
`wireIntOrNull`): Byte/Short/Int/Long
as before, sign and all — a powers mask
or handle with the high bit set is a
real bit pattern — and a real only when
finite, integral, and inside the Long
range (-2^63 reads as Long.MIN_VALUE,
2^63 refuses instead of saturating).
Group powers and the region handle read
through it; a malformed number takes
the field's existing absent default
(member powers fall back to
`default_powers`, a malformed default
to 0, the handle to 0), and ordinary
values read bit-for-bit. Both teleport
targets refuse a global X/Y at or past
2^32 m on their existing malformed
path; just below it the tile and local
remainder read exact.

Still standing, named for a later
survey: handle packing from map-block
grid coordinates (`regionHandleFor` —
an Int grid coordinate past 2^24 packs
meters past the 32-bit half) and a
huge finite global Z narrowing to a
Float infinity in the event teleport
target.

## Verification

Harness section 620, 8 checks: ordinary
group powers exact past 2^32 and via
the default; a powers real past the
Long range never saturating to all
bits; fractional/non-finite powers
taking defaults while integral
real/Float and negative Long read as
before; ordinary region handle exact;
past-range/fractional/NaN handle taking
the absent 0; boundary reals (-2^63,
2^63-1024, Long.MAX_VALUE) exact;
teleport globals at/past 2^32 refusing
with just-below exact; and a source
scan that no truncating
`Number.toLong()` remains in the two
wire parsers.
