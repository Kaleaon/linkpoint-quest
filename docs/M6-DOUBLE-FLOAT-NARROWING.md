# M6 step 568 — Double-to-Float narrowing

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `8a87acc64b3654f843000bd1e32dbdff9a6a4820`
(local `ebaa4b7b01b311002894f2bd364c39c5d790adec`,
tree `61d3f25bd933cd04e343473fd2fde2d95ed06619`
verified local = remote).

## The gap

Step 567 named the remaining shell
Double-to-Float narrowings survey
(coarse-nearby, teleport-history,
follow, and every other shell-owned
`.toFloat()` site). Grepping the shell
found these genuinely unsafe — a huge
or non-finite value narrowing to a
Float infinity / NaN, or aliasing a
position that is then acted on:

- TeleportFinish `Location` / `LookAt`
  (VrEventQueue): a huge or NaN wire
  real narrowed to an infinity / NaN
  arrival position or look direction
  the re-enter loop acts on; a huge
  finite real or Long narrowed to a
  finite Float far outside the region.
- Panel ray (PanelPointer): a finite
  aim/panel position past the Float
  range narrowed to infinity, the ray
  math went NaN, every NaN comparison
  read false, and a NaN hit (UV,
  distance, point) stood as a hover /
  click. The aim laser start and the
  FrameLoop object-touch laser had the
  same infinity start / NaN direction.
- Capture indicator: a finite head
  position past the Float range
  anchored both dots at infinity.
- Classified / pick teleports: a
  global X/Y at or past 2^32 m (the
  step-566 event/place bound) moduloed
  to a plausible local spot — far past
  it, to tile origin — a destination
  the record never named.
- Coarse nearby: the wire carries u8
  coordinates, but an out-of-byte slot
  difference-overflowed in Int and
  aliased a far resident as near —
  plotted on the radar and followed
  (the activity's follow position reads
  the coarse entry) — and `z * 4`
  wrapped.
- Teleport-history restore: stored Int
  coordinates rode through Float
  (`withArrival`'s shape), so a
  hand-edited coordinate past 2^24
  aliased to a neighbouring metre and
  the row refilled the teleport form
  with a destination never recorded.

Safe, left alone: follow bearing
(`atan2` is bounded and the tick
finite-guards positions); resident
plate sin/cos (bounded); sky-dome unit
verts; terrain Int indices; water
pixel angle (finite-checked) and time
(Long seconds fit Float); PBR channel
(coerced 0..1); audio volume (Int,
coerced); normalised quaternions
(components in [-1, 1]); rig / touch /
capture-sampler positions (Float-range
guarded in steps 545–549); event /
place / classified / pick locals once
bounded; scene head position (the
caller `placeHeadPose` Float-guards
it); environment colours (render-only,
trunk-derived). Vendored trunk
(`core/`) narrowings were not touched.

## The change

Shell-owned only; no trunk file
touched, no SEAM entry owed. Ordinary
values behave bit-for-bit.

- `vec3OrNull` refuses a component
  naming no finite Float; the arrival
  position also refuses past the
  4096 m coordinate limit. Either
  takes the absent path, so the region
  default (128/128/30, look +Y) stands.
- `panelRayHit`, the panel aim laser,
  the FrameLoop aim laser and
  `planCaptureIndicator` refuse a
  position (and, for the laser, an
  orientation) past the Float range on
  their existing null paths.
- Classified / pick refusal adds the
  step-566 bound: a global X or Y at
  or past 2^32 m refuses NO POSITION;
  just below reads as before.
- Coarse slots outside 0..255: our own
  slot reads as no slot (empty list /
  empty plot), an entry is skipped —
  in both `coarseNearbyFor` and
  `coarseRadarPlotFor`. Byte-boundary
  residents read exact.
- The history restore keeps each entry
  exactly as stored, with
  `withArrival`'s blank-region refusal,
  dedup and cap — no Float round-trip.

## Verification

Harness section 622, 8 checks, 7274
total: TeleportFinish huge/NaN/finite-
huge Location and LookAt taking the
absent default with ordinary exact;
panel ray past Float range hitting
nothing with the ordinary hit exact;
capture indicator past Float range
planning nothing; classified and pick
globals at/past 2^32 refusing with
just-below exact; coarse out-of-byte
slots never aliasing as near with the
255 boundary exact; history restore
keeping stored coordinates exact past
2^24 (dedup and blank-region refusal
kept); follow bearing bounded at
extreme finite positions; and a source
scan that the guards stand in the
shell files. Verify: section 622 all
passing; earlier runs each failed only
on an unrelated timing flake (texture
fetcher, then GetMesh fallback) and
two check-side mistakes fixed before
the passing run — harness PASS +
Android compile, native exit 127 (NDK
gone). Still owed: first run on a
Quest. Next: first Quest run;
HOME/reload and Asset Blacklist only
if Joe wants; DRM preparation not
taken.
