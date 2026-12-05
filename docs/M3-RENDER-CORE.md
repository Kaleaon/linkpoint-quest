# M3 render core — the trunk's 3D-backend-selector re-vendor (Dec 5, 2026)

Trunk head `98b61e9e` — commit `24c0ee3d` "feat: implement 3D
rendering backend selector" (plus the update-signer gate
`76a562ab` and the diagnostics auto-upload fix `98b61e9e`,
neither of which touches a file this shell vendors). The
trunk moved 3 commits past the quest's `e62cc9fb` pin, and
the one change touching vendored files was the render core:
`Geometry.kt` + `GpuTextures.kt` both changed, pulling in
one new file.

## What changed in the trunk

- `Geometry.packVertices` no longer allocates five direct
  `ByteBuffer`s per mesh/skin update (quats, normals,
  positions, uvs, triangles). It reuses pooled native-order
  direct slabs from the new `NativeBufferPool` (power-of-two
  buckets, `minSlabBytes` 4 KiB, `maxRetainedSlabBytes` 2 MiB,
  `maxTotalRetainedBytes` 8 MiB for the Geometry pool), with a
  `try` / `finally` returning every slab — including the
  three conditional ones (`posBuf` / `uvBuf` / `triBuf`) —
  and a `Geometry.releaseScratchBuffers()` for teardown.
  Output is behaviour-identical: same packed bytes, same
  `Box`, same `SurfaceOrientation` call.
- `GpuTextures` no longer counts uploads with a bare
  `uploadsThisFrame` int. It paces them through the new
  `TextureUploadBudget` (defined in `NativeBufferPool.kt`):
  `MAX_UPLOADS_PER_FRAME` 6 → **8**,
  `MAX_PRELOAD_UPLOADS_PER_FRAME` still 4, and a new
  `MAX_UPLOAD_BYTES_PER_FRAME` of **4 MiB**. The budget
  admits the first upload of a frame unconditionally, so a
  single texture larger than the byte cap never starves; a
  burst of 1024×1024 arrivals can no longer stall one frame
  on bytes alone. `uploadsDeferredThisFrame` is now a `val`
  reading the budget (was a `var` with a private setter —
  readers are unaffected), and `bytesUploadedThisFrame` is a
  new read.
- The rest of `24c0ee3d` stays in the trunk: the GLES
  backend (`gles/`), the shared culler / diagnostics /
  pose-coordinator (`world/shared/`), the typed material
  cache keys (`MaterialCacheKeys.kt`, `Materials.kt`
  internals), and the `WorldRenderer` refactor. The quest
  does NOT vendor `Materials.kt` (its shell-owned
  `WorldMaterials` mirrors the `face()` contract, whose
  signature is unchanged), `WorldRenderer.kt`
  (`SyncedWorldScene` is shell-owned and Filament-only), or
  `HudRenderer.kt` (its only addition is
  `collectActiveMaterialInstances`, supporting the trunk's
  retired-instance reclamation — the quest has no HUD prims
  to collect). No action on any of those.

## What this chunk does

- `viewer/world/Geometry.kt` — re-vendored byte-identical at
  trunk head `98b61e9e`, blob
  `24954de187616d994e424f87767b710251b10457`.
- `viewer/world/GpuTextures.kt` — re-vendored byte-identical
  at trunk head `98b61e9e`, blob
  `173cdfa5e2735dd96ce966be1719e8bda8b4dc48`.
- `viewer/world/NativeBufferPool.kt` — NEW, vendored
  byte-identical at trunk head `98b61e9e`, blob
  `6114538a2642fd4f976e932d03fbd1214cb853d6` (the pool +
  `TextureUploadBudget`; pure `java.nio`, no Android
  imports, host-testable).
- `FilamentStereoRenderer.destroy()` releases the pooled
  slabs (`Geometry.releaseScratchBuffers()`) after the Engine
  is destroyed — no upload can run after that point, and the
  pool is renderer-lifetime, not scene-lifetime, so it is
  released with the renderer rather than the scene.
- The "six uploads a frame" wording is updated everywhere it
  appeared (`docs/SCOPE.md`, `docs/SEAM.md`,
  `docs/M3-BAKED-TEXTURES.md`, `docs/M3-ATTACHMENT-TEXTURES.md`,
  `quest/render/SyncedWorldScene.kt`): eight uploads a frame
  plus the 4 MiB byte cap.

## Verification

Host-verified by ProbeHarness section 51 (7 checks, 890
total): the `NativeBufferPool` blob pin, the trunk's
`FilamentSharedCoreTest` assertions ported verbatim
(power-of-two bucketing + same-instance reuse, oversized
bypass + eviction on cap, `withScratch` releasing on
exception, the budget's count + byte caps with the
never-starve first upload), the budget defaults (8 / 4 /
4 MiB), and `Geometry.releaseScratchBuffers()` as a safe
no-op when empty. The existing `world Geometry blob sha`
and `baked GpuTextures blob sha` checks now pin the new
blobs. Android compile + NDK compile (real + stub) clean.

## Still owed

Layer 2, first run on a Quest. The pool's retained slabs
are bounded (8 MiB total for Geometry), so a long session
cannot pin unbounded native memory through mesh uploads;
the budget's byte cap is a starting value to tune
on-device — a 4 MiB frame of 1024×1024 uploads is the
trunk's pick, not a measured Quest number.
