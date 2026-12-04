# M2 world sync (landed Dec 4, 2026)

The world sync behind `FilamentWorldScene`: the trunk
`WorldRenderer.syncObjects` discipline, running on the LEFT eye
once per frame, drawing the region's prims (and the avatar
placeholder) into the stereo views.

## What it is

- `quest/render/WorldSync.kt` (pure Kotlin, harness-tested): the
  sync engine. It takes a `WorldSnapshot` (the region's objects
  as `SimObject`s with WORLD positions, plus the environment,
  plus the scene-store version) and the head position, and
  returns a `SyncPlan` — what to build, what moved, what to
  destroy, and the stats. The Filament side applies the plan.
- `quest/render/SyncedWorldScene.kt` (Android): the
  `FilamentWorldScene` that owns the engine-side scene. It pulls
  the snapshot from a `WorldSnapshotProvider`, runs the sync,
  applies the plan (upload via the vendored `Geometry`, build
  via `RenderableManager`, materials via `WorldMaterials`), and
  applies the environment (sky colour + relight) when it changes.
  With no snapshot it draws the trunk `Lighting` sky and nothing
  else — the honest placeholder the sky-only scene was.
- `quest/render/WorldMaterials.kt` (Android, shell-owned): the
  minimal materials loader for the object sync — the `prim` +
  `prim_blend` materials only, with the trunk's `face()` parameter
  contract verbatim. See below for why the trunk's `Materials`
  was NOT vendored whole.
- The renderer calls `worldScene.update(dt, nowNanos, headPosition)`
  once per frame on the LEFT eye (the seam gained the head
  position — the camera the sync culls from, as the trunk culls
  from its camera position). `SkyboxWorldScene` is deleted; the
  synced scene replaces it.

## The discipline (trunk head e5839404)

- Sync when the version changes, or every 500 ms.
- Candidates sorted by distance, nearest first; draw distance
  128 m and 1000 objects max (`WorldRenderOptimization` defaults).
- At most 40 new builds per sync; a create-capped object stays
  kept and is built on a later sync, never destroyed for being
  unbuilt.
- A changed signature rebuilds (destroy + create); motion alone
  only moves the transform.
- Signature: the trunk's field order (params, owner key 0,
  sculpt asset, LOD null, textures, material ids); avatars keep
  the trunk's constant `0x41564154`. Scene overrides, mesh LOD,
  and GPU-skinning flags are session-dependent and excluded —
  documented in `WorldSync.kt`.
- Avatars draw as the trunk's placeholder prim (`PrimParams`
  profileCurve 0, scale 0.55 × 0.55 × 1.8) with the trunk's
  avatar fallback appearance; the real avatar body renderer is
  a follow-up.
- Mesh/sculpt objects have no asset fetcher in this shell yet:
  they count as pending / skipped, never as drawn — nothing is
  faked, and `meshesFailed` stays 0 because no failure
  information exists to report.
- Parented objects (attachments) are counted and skipped — the
  avatar/attachment step owns them.
- Faces start untextured (`uUseTexture` 0, white fallback); the
  texture refresh lands with the session feed.

## Vendored (byte-identical, trunk head e5839404 — pins in SEAM.md)

- `core/scene/`: `PrimVolume.kt` (MeshFace/PrimMesh/build),
  `Objects.kt` (PrimParams/SimObject/ObjectChange),
  `Math.kt` (Vec3/Quat), `TextureEntry.kt`
  (FaceAppearance/TextureEntry), `LightParams.kt`,
  `Particles.kt`, `ObjectMedia.kt`, `MediaPlayback.kt`
  (ObjectMediaPlayback), `DynamicPrimEffects.kt`
  (FlexibleParams/TextureAnimParams).
- `core/llsd/`: `Llsd.kt`, `LlsdBinary.kt` (ObjectMedia's LLSD).
- `viewer/world/Geometry.kt` (upload/transform; the head
  version also carries mirror/rigged upload helpers the sync
  does not call — `mirrorFace` is unused by the trunk's
  `WorldRenderer` too).
- Assets: `materials/prim.filamat`, `materials/prim_blend.filamat`.

## Why the trunk's Materials.kt was NOT vendored

At head e5839404 `Materials.kt` is the full PBR / water / lit /
terrain / sky / particle system (571 lines): it loads 12+
materials, references `ResolvedPbr`, `SpotProjector`,
`TextureSlot`, `TextureTransform`, `WaterPrimRender`, and
`MobileMaterialCompiler` (on-device matc). Its closure is a
vendor project of its own. The sync needs only the unlit prim
path, so `WorldMaterials` implements exactly that path with the
trunk's parameter contract verbatim (`uColor`, `uGlow`,
`uFullbright`, `uUseTexture`, `uUvXform`, `uRotation`,
`uTexture`, `uLightDir` / `uLightColor` / `uAmbientColor`) and
the trunk's `Lighting` defaults. The full Materials vendor
lands with the terrain / water / lit-material steps that need
those materials.

## What is NOT here yet (follow-ups, in order)

1. **Session feed** — a `ViewerSession` → `WorldSnapshot`
   provider for the activity (login → session → scene store →
   world transforms). Until it lands the provider is null and
   the scene draws the sky. This is the next M2 chunk.
2. **Terrain** — `TerrainRenderer` + heightmap + region terrain
   packets, behind the same scene.
3. **Environment** — the sky dome + water plane
   (`EnvironmentRenderer`) + water height from the region.
4. **Textures** — the texture fetcher + `refreshTextures`, so
   faces stop being white.
5. **Mesh/sculpt fetchers** — mesh LOD + sculpt maps, so those
   objects stop counting as pending.
6. **Avatar body + attachments** — the real avatar renderer and
   the attachment transforms, replacing the placeholder prim.
7. **Full Materials vendor** — PBR / lit / terrain / sky / water
   materials (see above).
8. **Frustum culling** — the trunk's `FrustumCuller` beyond the
   8 m near-camera guard; the shell culls by distance only.

## Verification

`hidden_files/verify.sh`, exit 0, "M2 verify OK" (first run — no
fixes needed):

- Harness **251 checks, 0 failures** (was 208; +43 world checks:
  vendored blob SHAs for the 12 scene/llsd files + Geometry +
  both `.filamat` assets, prim-volume / avatar-shape builds,
  geometry transforms, and the sync decisions: throttle,
  version-bump, motion-only move, param-change rebuild,
  removal destroy, distance cull + edge, create cap, max
  objects, avatar placeholder, mesh/sculpt pending, non-prim
  skip, attachment skip, environment-change flag, signature
  texture change, face-appearance rules, negative scale,
  head-position guard, re-add after destroy, shared prim cache).
- Android compile clean (one warning: Filament 1.81.0 deprecates
  the `Texture.PixelBufferDescriptor(Buffer, Format, Type)`
  constructor `WorldMaterials` uses for the 1×1 white texture —
  cosmetic, left as-is).
- NDK compile clean (real + stub).
- Host probe 5/5 stub + 4/4 real; host session 12/12 stub +
  14/14 real; host swapchain 17/17 stub + 18/18 real; host copy
  22/22 stub + 23/23 real; host frame 19/19 stub + 20/20 real.
- No SDK downloaded; disk stayed 52 GB (below the 55 GB floor) —
  source-only work. Gradle never invoked. Nothing has run on a
  Quest.

## UNVERIFIED-ON-DEVICE

Nothing here has run on a Quest. The sync is harness-verified
(pure decisions) + compile-verified (Filament calls); the first
headset run still has to show prims in-world.
