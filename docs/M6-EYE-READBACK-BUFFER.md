# M6 step 563 — eye readback buffer

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## The gap

Step 562 named the next M6 survey. The
bone-palette allocations are bounded
(the system body's joint count is the
fixed rig's 158; a worn mesh's is a
decoded joint-name list's size), the sky
dome's subdivision count is a constant,
terrain is bounded by its 256-sample
grid, and every paging drop clamps its
page first. The remaining Int-sized
allocation was the stereo renderer's
per-eye read-back buffers, sized as
`ByteBuffer.allocateDirect(width *
height * 4)` in Int arithmetic over the
native swapchain view's extents (the
activity passes `swapchains.views[0]`'s
width/height; read-back stands in copy
mode).

- A 65536×65536 extent wraps to a
  zero-capacity buffer, and 40000×40000
  to an undersized positive one;
  `readPixels` then fills the buffer at
  the full extent, and the undersized
  buffer is what the copy pipeline would
  hand on.
- The first extent past Int.MAX_VALUE
  bytes (536870912×1) wraps negative and
  the allocation throws inside the
  renderer constructor, after the engine
  and targets already stand.
- The constructor required only positive
  extents; nothing bounded the byte
  count. Step 561 hardened the copy and
  quad guards downstream, but the
  read-back allocation itself still
  wrapped.

## The change

Shell-owned only; no trunk file touched,
no SEAM entry owed. One shared
`eyeReadbackBuffer(width, height)` (with
`eyeReadbackCapacity` for the pure byte
count) in `EyeCopyPipeline.kt` — beside
the read-back source contract the
renderer implements — computes the byte
count in Long and refuses on the require
path (oversize names the true byte
count) before allocating. Both renderer
buffers call it; ordinary extents
allocate exactly what they did,
bit-for-bit. A refusal still lands in
the activity's renderer-construction
catch, which reports it and tears the
session down, as the negative-wrap throw
did — only now the zero/undersized wraps
refuse too instead of standing.

## Verification

Harness section 617, 8 checks: ordinary
extents exact (direct buffer + Quest
Pro-sized capacity), the largest
in-range capacity exact without
allocating it, the wrapping 65536×65536
and undersized-positive 40000×40000
extents refusing with the true byte
count named, the first past-Int.MAX_VALUE
extent refusing before allocating,
non-positive width and height refusing,
and a source scan that no Int-sized
readback allocation remains in the
renderer.
