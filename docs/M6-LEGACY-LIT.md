# M6 step 402 — legacy-lit switch

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 400 lit material faces through the trunk lit
variants and recorded one deliberate divergence:
legacy faces with no material stayed on the unlit
prim path, where the trunk lights them through
`LEGACY_PRIM_PBR`. Step 401 fed the slot textures
and left the switch as the recorded next chunk.

Survey found it genuinely workable in one step.
The trunk rule is small and whole at trunk main
`b985a099`: `LEGACY_PRIM_PBR` (base white,
metallic 0.0 so non-PBR wood/stone/foliage do not
render as solid metal, roughness 0.85, emissive
0, OPAQUE, cutoff 0.5, single-sided, no slot
textures/transforms) stood in wherever a face
resolves no material (`pbr ?: LEGACY_PRIM_PBR`),
then the same `LitMaterial.litVariant` selection
step 400 already ported — fullbright unlit,
OPAQUE only when actually opaque, else blend.
No new vendor, no new constants beyond the
fallback itself.

Two interactions had to carry, not be dropped:

- **Texture-alpha blend (step 391).** A legacy
  face whose bound texture carries alpha draws
  blended (foliage, windows) and switches back
  when the texture evicts. On the lit path that
  is an opaque↔blend lit-variant move, so a
  legacy plan's variant follows the bound
  texture while a material plan's stays fixed by
  its alpha mode.
- **The fallback faces.** The avatar placeholder
  and the white fallback never resolved a real
  face; the trunk lights legacy prims, not its
  avatar placeholder (that has its own
  `AVATAR_SKIN_PBR`, not consumed here). The
  resolver's raw TE colour is the distinguisher:
  a real legacy face carries it, a fallback
  carries null and stays unlit. Fullbright stays
  unlit, legacy or material.

What still does not land, and is not faked:
legacy normal/specular channels — this shell
resolves none, so the lit instance keeps
`uLegacySpecularMode` 0; normal scale /
occlusion / emissive strength at glTF defaults;
the reflections cubemap remains its own chunk.
Every legacy face now owns its lit instance
(textureless ones included, where the shared
unlit cache served before) — the trunk caches
lit instances by key; that cache is a later
optimisation, recorded here rather than silently
assumed free. This changes every unmaterialled
prim's lighting model at once, which is exactly
why it was its own chunk: first run on a Quest
is the calibration.

## What landed

- Pure `LEGACY_PRIM_PBR` in `PbrLitPlan.kt` with
  the trunk values whole; `planPbrLit` stands it
  in when `pbr` is null (the trunk's
  `pbr ?: LEGACY_PRIM_PBR`), so a legacy face
  plans lit — linearised TE colour × white,
  matte dielectric factors, no slots, identity
  KHR — while fullbright and null-raw-colour
  faces still plan null. `PbrLitPlan.legacy`
  marks the fallback plans.
- Pure `forTextureAlphaBlend(blend)`: a legacy
  plan moves between the opaque and blend lit
  variants under `primFaceBlend`'s answer
  (appearance alpha already folded in, so a
  translucent legacy face stays blend); a
  material plan returns unchanged.
- `resolvedFaceAppearance`: the legacy path now
  carries `rawColor` (pbr stays null, the legacy
  marker), so the plan can tell a real legacy
  face from the avatar/white fallback.
- `SyncedWorldScene`: legacy faces build lit
  (resident alpha texture takes the blend
  variant from the first frame), the rebind /
  destroy-callback path swaps the caller-owned
  instance whole on a texture-alpha variant
  change and rebinds in place otherwise, and
  `legacyLitFaces` counts the fallback-lit faces
  beside `pbrLitFaces`. Environment changes
  already refreshed lit faces' fog block; legacy
  faces ride that now instead of the unlit light
  trio.
- SEAM difference updated (legacy lights since
  402; no projector/amblit/reflections yet).
- Harness section 454's legacy assertions
  updated to the new truth.

Harness section 456
(`tools/ProbeHarnessLegacyLit.kt`), 7 checks.

## Landing

Step landed Dec 16, 2026: remote
5edcc3b98bf6a54ce0daeab33ea18485066b2f43, tree
a1ffb3a5a27b962698dbfdd1ab5a105d227b4325 verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: run 1 exit 0, "M2 verify OK", 5433 total.
UNVERIFIED-ON-DEVICE.
