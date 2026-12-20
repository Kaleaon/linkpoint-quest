# M6 step 562 — panel pixel allocation

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## The gap

Step 561 named this survey: the panel
pixel allocations. All 55 shell sites
(54 files under `quest/xr`; the area
search panel has two) allocated their
RGBA8 buffer as
`ByteArray(width * height * 4)` in Int
arithmetic.

- A 65536×65536 extent wraps to a
  zero-length array; the shared drawing
  primitives (`setPixel` and friends,
  which index `(y * width + x) * 4`
  unchecked) then write past it.
- The first extent past Int.MAX_VALUE
  bytes (536870912×1) wraps negative and
  the allocation throws a bare
  NegativeArraySizeException instead of
  the rasterizers' standing require
  refusal.
- Most rasterizers required positive
  extents first; the nameplate
  rasterizer, whose extent derives from
  the text, required nothing.

The extents are caller- or
runtime-reported (the quad swapchain's
created size), so no site could trust
them to stay small. The two remaining
`ByteArray(w * h * 4)` sites are
vendored trunk (`TextureData`,
`GpuTextures`) and were not touched.

## The change

Shell-owned only; no trunk file touched,
no SEAM entry owed. One shared
`panelPixelBuffer(width, height)` in
`PanelPixels.kt` — beside the palette,
font, and primitives every rasterizer
already shares — computes the byte count
in Long and refuses on the existing
require path (same non-positive messages;
oversize names the true byte count)
before allocating. All 55 sites call it;
ordinary extents allocate exactly what
they did, bit-for-bit.

## Verification

Harness section 616, 8 checks: ordinary
extents exact (helper + keyboard), the
wrapping 65536×65536 extent refusing on
both the keyboard and the login form
with the true byte count named, the
first past-Int.MAX_VALUE extent refusing
before allocating, non-positive width
and height keeping the standing
messages, the nameplate allocation still
matching its pixel size, and a source
scan that no Int-sized panel allocation
remains in the shell.
