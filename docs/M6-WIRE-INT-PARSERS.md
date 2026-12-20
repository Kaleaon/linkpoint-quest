# M6 step 565 — wire int parsers

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## The gap

Step 564 named the remaining shell
`Number.toInt()` sites: `InventoryFetch`,
`GroupMemberData`, `VrParcelMusic`. All
truncated rather than refusing:

- Inventory: a Long `base_mask` of
  2^32+0x4000 aliased to permission bits
  0x4000 — and the rename path writes
  the whole record back, so an aliased
  mask would be written to the grid as
  the item's real permissions. Type,
  inv_type, flags, sale type/price,
  creation date, folder type/version
  aliased the same way; fractional
  reals dropped their fraction, NaN
  became 0.
- Group members: `member_count`,
  `donated_square_meters`, and the
  title index aliased — a title index
  of 2^32+1 named the second title.
- Parcel: `LocalID` aliased another
  parcel, area / prim counts / media
  width and height aliased, and the
  media bool read 2^32 as 0 — false.

## The change

Shell-owned only; no trunk file touched,
no SEAM entry owed. Step 564's
`exactIntOrNull` is shared now through
`wireIntOrNull` (VrEventQueue.kt): Byte/
Short/Int as before, a Long only inside
the Int range, a real only when finite,
integral, and in range. Every site above
reads through it; a malformed number
takes the field's existing absent
default (-1 / 0 / null, the member count
falling back to the listed size), and
ordinary Int / integral Long / integral
real values read bit-for-bit. The parcel
media bool reads any finite nonzero
number as true; NaN and infinity read
false.

Still standing, named for a later
survey: `Number.toLong()` sites (group
powers, region handle) truncate the
same way past the Long range.

## Verification

Harness section 619, 8 checks: ordinary
inventory item / group reply / parcel
exact; Long values past 2^32 taking
absent defaults in all three parsers
(never aliasing mask, title, or parcel
id); fractional and non-finite numbers
taking defaults; integral Long/real
reading as before; the media bool true
at 2^32, false at 0 and NaN; and a
source scan that no truncating
`Number.toInt()` remains in the three
parsers.
