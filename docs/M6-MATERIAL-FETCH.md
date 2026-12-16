# M6 step 389 — MaterialFetcher wiring (base material asset fetch)

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 388 landed the override reader: faces resolve
through their cached 0x4175 overrides, and the
planner (`resolvedFaceAppearance`) already took a
base-material lookup. That lookup answered null —
the trunk's `MaterialFetcher` (AT_MATERIAL download
over the region's ViewerAsset capability,
`?material_id=<uuid>`, LLSD envelope + glTF JSON
parse in `GltfMaterial::parseAsset`) was vendored
in `core/scene/AssetFetcher.kt` but never
instantiated in this shell, so resolution stopped
at override → sDefault and a face whose material
lives only in the base asset (no override) drew
its raw TextureEntry appearance.

The wiring points already existed: `ViewerAsset`
is in the trunk's `Caps.WANTED`, so the caps map
stored per connect already carries its URL
(`RegionConnect.viewerAssetCapability`, the
notecard/script fetch route); the mesh and texture
fetchers are created beside it in
`fetchCapsAndEnvironment` and cleared with the
circuit in `closeCircuit`; and the sync re-runs at
least every 500 ms even at an unchanged store
version, so an asset arriving between world
changes still gets a sync to rebuild on.

## What landed

- `RegionConnect` creates the trunk
  `MaterialFetcher` over `viewerAssetCapability`
  when the caps land, beside the mesh/texture
  fetchers, and wires the session's new
  `baseMaterialFetch` hook to request+peek
  (asking starts the download; the trunk's
  call-every-frame discipline — cheap once
  started, results including failures remembered).
  `closeCircuit` unwires the hook and clears the
  fetcher with its cache, so the next region never
  fetches on the old region's URLs; a region
  without ViewerAsset leaves the hook answering
  null and faces resolve override → sDefault,
  never a pretend asset.
- Pure helpers in `MaterialOverrideRender.kt`:
  `neededBaseMaterialIds` (distinct non-null face
  material ids; avatars skipped — their faces keep
  the null appearance), `arrivedBaseMaterials`
  (ask once per distinct id, pending/failed stays
  out of the map), and `resolvedMaterialSignature`
  (each override/material face folds its resolved
  fingerprint, override → arrived base →
  sDefault).
- `ViewerSession.snapshot()` fills
  `WorldSnapshot.baseMaterials` through the hook;
  `WorldSync` folds `resolvedMaterialSignature`
  into the object signature (superseding the
  step-388 override-only fold) and `SyncCreate`
  carries the object's arrived bases, so a base
  asset landing rebuilds the drawn object on the
  next sync. A bare sDefault asset resolves
  exactly as the pending fold did, so it owes no
  rebuild — the drawn appearance is already what
  it would produce.
- `SyncedWorldScene.buildDrawn` passes the
  create's base map as the planner lookup: faces
  now resolve override → base → sDefault whole.
  The colour multiply and blend choice affect
  drawing; the resolved texture id rides the
  appearance for the prim texture feed.

Recorded gaps, not faked: prim faces still build
untextured (the prim texture feed is its own
chunk — it can now sample the resolved
BASE_COLOR id); metallic/roughness/emissive/
normal slots, the MASK alpha-cutoff discard, and
the material UV transform still need the PBR
shader chunk; no disk cache is wired for the
fetcher (the mesh/texture fetchers in this shell
run without one either).

No trunk change, no SEAM entry owed. Harness
section 443 (`tools/ProbeHarnessMaterialFetch.kt`),
12 checks.

## Landing

Step landed Dec 15, 2026: remote
24ed3b340da34aa1f07a9c94d2fa75d13da7803b, tree
c50bb1a6cef43893120e20f53d154c1cde3888a0 verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: run 1 exit 0, "M2 verify OK", harness
section 443 (12 checks, all PASS), 5281 total;
Android compile and native host suites green in
the same run.
No vendored-trunk change, no SEAM entry owed.
UNVERIFIED-ON-DEVICE.
