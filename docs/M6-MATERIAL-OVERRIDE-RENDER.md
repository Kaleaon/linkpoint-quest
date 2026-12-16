# M6 step 388 — GLTF material-override renderer reader

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 386 landed the GenericStreaming 0x4175
dispatch, so per-face GLTF material overrides now
cache in the scene store (`SceneStore.applyOverride`,
read back through `overridesFor`). Nothing read them:
`overridesFor` had no caller, `ResolvedPbr.resolve`
and `effectiveBaseColorTexture` /
`effectiveSlotTexture` had no caller outside their
own file, and the world scene built every prim face
from the raw TextureEntry appearance alone. A cached
override could arrive, replace, and clear without
ever touching a drawn face. The sync signature even
recorded the gap: "minus the parts that need the
live session: scene overrides, mesh LOD, and the
GPU skinning flags."

The rest of the PBR stack is not in this shell yet,
and this step does not pretend otherwise:
`MaterialFetcher` (the trunk's AT_MATERIAL download)
is never instantiated here, `WorldMaterials` is the
unlit prim subset, and world prim faces still build
untextured (`materials.face(app, null, …)`).

## What landed

- Pure `MaterialOverrideRender.kt` (quest/render):
  `resolvedFaceAppearance(obj, faceIndex, overrides,
  baseMaterial)` resolves one face through its cached
  override following the trunk's documented rules —
  per field override → base asset → sDefault
  (`ResolvedPbr.resolve`); the face colour × the
  material base-colour factor multiply in the
  renderer (the trunk's note on
  `ResolvedPbr.baseColor`), clamped to the
  appearance's 0..1 range; the sampled base-colour
  texture is `effectiveBaseColorTexture`'s answer
  (media wins, then the material BASE_COLOR slot,
  then the TextureEntry texture). Blend when the
  resolved alpha mode is BLEND or the multiplied
  alpha drops under the opaque line. No override and
  no base asset: the raw TE appearance stands exactly
  as before, blend by its alpha alone. Avatars and
  textureless objects keep the null appearance and
  the caller's fallback.
- `overrideSignature(overrides)`: each face's
  resolved fingerprint (`ResolvedPbr.fingerprint` —
  "the renderer re-applies when this moves"), face
  order normalised; null/empty fold to 0.
- `WorldSync`: the snapshot carries per-object
  override maps, `SyncCreate` carries the object's
  map to the scene, and the signature folds
  `overrideSignature` — an override landing,
  changing, or clearing rebuilds the drawn object on
  the next sync instead of waiting for an unrelated
  change. (`applyOverride` already bumped the store
  version, so the sync runs.)
- `ViewerSession.snapshot()` fills the override maps
  from `store.overridesFor` for the listed objects.
- `SyncedWorldScene.buildDrawn` resolves each face
  through `resolvedFaceAppearance` and draws with
  its blend choice. The base-asset lookup answers
  null today (no fetcher in this shell), so
  resolution is override → sDefault until the fetch
  chunk lands; the planner already takes the lookup,
  so that chunk only wires `MaterialFetcher.peek`
  through. The colour multiply and blend choice
  affect drawing now; the resolved texture id rides
  the appearance for the prim texture feed.

Recorded gaps, not faked: metallic/roughness/
emissive/normal slots and the MASK alpha-cutoff
discard have no shader in the unlit prim subset —
MASK reads opaque unless the multiplied alpha
itself blends; the material UV transform rides
with the PBR shader chunk (TE repeat/offset/
rotation/glow/fullbright stand meanwhile); the
base material asset fetch is its own chunk.

No trunk change, no SEAM entry owed. Harness
section 442 (`tools/ProbeHarnessMaterialOverrideRender.kt`),
17 checks.

## Landing

Step landed Dec 15, 2026: remote
e17bcff3c6cb0a4775ca05597030d23291d30699, tree
1066e210e63b589c36b5b127f797eb12ea0c0bdc verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: run 1 exit 0, "M2 verify OK", harness
section 442 (17 checks, all PASS), 5269 total;
Android compile and native host suites green in
the same run.
No vendored-trunk change, no SEAM entry owed.
UNVERIFIED-ON-DEVICE.
