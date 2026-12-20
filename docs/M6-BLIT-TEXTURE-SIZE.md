# M6 step 560 — blit texture size

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## The gap

The media-frame survey (step 559) found
the wrapping shape in the packers; the
next M6 survey found it again in
`blitTextureData` (`VrProfilePicture.kt`,
the profile-picture / texture-preview
blit):

- The level-0 size check computed
  `texture.width * texture.height * 4`
  in Int. A 65536×65536 texture wraps to
  zero bytes, so a short level 0 passed
  and the blit indexed past it — a
  crash, not the documented throw.
- The panel buffer's size was never
  checked at all: a destination shorter
  than `width × height × 4` was written
  past instead of refused.
- The nearest-neighbour products
  (`dy * texture.height`,
  `dx * texture.width`) and the index
  products overflowed Int for huge
  extents, before the division could
  bring them back into range.
- A huge box mostly or wholly off-panel
  looped over every cell of the box,
  clipping one cell at a time — an
  Int.MAX_VALUE-wide box is billions of
  iterations to draw nothing.

## The change

Shell-owned only (the one blit file);
no trunk file touched, no SEAM entry
owed. Size and index arithmetic is Long
now: both buffers are checked against
their true byte counts on the existing
`require` path, the box is clipped to
the panel intersection before looping
(only the intersection is walked,
however large or far off-panel the box
claims to be), and the Long indices —
proven inside both buffers by the size
checks — cast back to Int exactly.
Ordinary blits, the row flip, the
alpha blend, and partly-off-panel
clipping are bit-for-bit.

## Verification

Harness section 614, 8 checks: ordinary
flip/scale bit-for-bit; wrapping
65536×65536 texture refused; wrapping
panel extent refused; short panel
buffer refused; exact-fit buffers stand
with one byte short refusing; huge
off-panel box clips and writes nothing;
partly off-panel box draws the visible
part; blend and transparent pixels
unchanged. Also added the new harness
file to verify.sh's explicit list.

## Still owed

First run on a Quest. Next: the next
M6 survey (NativeXrCopy /
NativeXrQuad pixel-count checks carry
the same Int shape). HOME/reload and
Asset Blacklist only if Joe wants them;
DRM preparation not taken.

## Landing

Remote 59367d22de60d65883a75f2795c6dcfd5b8ab148 (tree
088a228e0bb45bbf77d420341cf36408a5bad473, verified local =
remote), sync gate OK, 422 standing, patch_ref 200.
Harness section 614, 8 checks, 7210 total; fixed verify.sh
single run harness PASS (614 included, no FAIL) + Android
compile passed, native exit 127 (NDK gone, standing).
