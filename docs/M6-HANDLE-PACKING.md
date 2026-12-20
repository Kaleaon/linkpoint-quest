# M6 step 567 — handle packing

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## The gap

Step 566 named the handle-packing
survey. The shell packs a region handle
(`(metersX shl 32) or metersY`) in
three places; the event/place tile math
was bounded in step 566, leaving
`regionHandleFor` (VrTeleport.kt),
which packed a map block's Int grid
coordinates unchecked:

- A grid coordinate at or past 2^24
  packs meters past the handle's 32-bit
  half: 2^24 * 256 is 2^32, so an X of
  16777216 aliased coordinate 0, and a
  Y that large ORed into the X half.
- A negative coordinate sign-extended
  across both halves.

The wire's MapBlockReply coordinates
are u16, so a real reply never reaches
this — but the pure model aliased
another region instead of refusing,
unlike every neighbouring teleport
model.

The survey's other half was the huge
global Z. The event target's Double Z
narrowed to a Float infinity past the
Float range, and neither the event nor
the place target bounded Z at all,
while the teleport form and the
classified/pick teleports already
refuse Z past the 4096 m region height
limit (their narrowing was safe for
exactly that reason).

## The change

Shell-owned only; no trunk file
touched, no SEAM entry owed.
`regionHandleFor` refuses (its existing
null path, first match still winning)
a grid coordinate outside
`0 until 2^24`; ordinary and boundary
coordinates pack bit-for-bit, the
largest (16777215) packing meters
4294967040 in each half. Both teleport
targets refuse a global Z past
`TELEPORT_COORD_MAX_Z` on their
existing malformed path; Z at exactly
4096 reads as before.

Still standing, named for a later
survey: the remaining shell
Double-to-Float narrowings outside the
teleport family (coarse-nearby deltas,
teleport-history store, follow math) —
which of them a wire value can drive
past the Float range.

## Verification

Harness section 621, 8 checks: ordinary
grid coordinates pack exact (including
the u16 maximum); the largest
coordinate below 2^24 exact; grid X at
or past 2^24 refusing instead of
aliasing coordinate 0; grid Y past
2^24 and negative coordinates
refusing; a malformed first match
refusing with a later valid namesake
never winning; event Z at 4096 reading
and past it (including the
Float-infinity range) refusing; place
Z likewise; and a source scan that the
guards stand in the three packing
files.
