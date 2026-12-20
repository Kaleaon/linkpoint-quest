# M6 step 573 — classified/pick positions refuse roundToLong saturation

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `c7864c2d1049f49c030874a2324410210f46e4a2`
(local `237cf118c220011924a35489ac82494ef10e16ce`,
tree `500fc3da454527f329f00698bae72e3a429f5aad`
verified local = remote).

## The gap

Steps 569-572 surveyed shell numeric
conversions that saturate or wrap.
Step 572 named the classified/pick
position text's `roundToLong()`
saturation, and the survey confirms it
genuinely unsafe — the coordinates are
the grid's unbounded wire doubles
(`AvatarClassifiedDetail` /
`AvatarPickDetail` `posGlobalX/Y/Z`,
steps 359/381):

- A finite coordinate at or past 2^63
  saturated `roundToLong()` to
  `Long.MAX_VALUE`, so the detail read
  a guessed 9223372036854775807 m —
  and every larger coordinate read the
  same metre, distinct wire positions
  aliased to one place.
- Below -2^63 it saturated to
  `Long.MIN_VALUE` the same way.
- Only non-finite coordinates read
  "-", the absent form; a huge finite
  one claimed a place it never named.
  (NaN never reached `roundToLong()` —
  the finite check already stood — so
  its `IllegalArgumentException` was
  not reachable here.)

The classified/pick teleports over the
same coordinates were already bounded
(steps 566-568: at/past 2^32 refuse
NO POSITION, Z past 4096 refuse), so
the position text was the remaining
unbounded consumer.

## The fix

Shell-owned only
(`VrClassifiedDetail.kt`,
`VrPickDetail.kt`), no trunk change,
so no SEAM entry is owed:

- A coordinate rounds only inside the
  Long range, -2^63 <= value < 2^63
  (the step-566 `exactLongOrNull`
  boundary). Outside it the coordinate
  reads "-", the existing non-finite
  absent form, per coordinate — the
  other coordinates still stand.
- Boundary exact: -2^63 itself is
  `Long.MIN_VALUE` and reads whole;
  the largest Double below 2^63
  (9223372036854774784) rounds exact;
  2^63 itself refuses.
- Ordinary positions are bit-for-bit.

Safe and left alone: the
classified/pick teleports (bounded,
steps 566-568), the event teleport's
tile `toLong()` (566-567), the wire
Long parsers (566), the media volume
tenths `round().toLong()` (571), the
stereo frame budget `toLong()` (a
trunk constant fraction), and the
vendored trunk `DiskByteCache`
high/low-water `roundToLong()` sites
(total limit clamped to
`MAX_TOTAL_CACHE_BYTES`, ratios
clamped 0.25..0.99, bucket share
coerced into range — trunk-owned in
any case, no shell fix owed). Those
are the only other `roundToLong()`
sites in the tree.

## Verification

Harness section 627
(`tools/ProbeHarnessPositionRoundSaturation.kt`),
8 checks, 7314 total; verify.sh list
updated. UNVERIFIED-ON-DEVICE.

Next: first Quest run; HOME/reload and
Asset Blacklist only if Joe wants; DRM
preparation not taken.
