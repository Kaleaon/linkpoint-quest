# M6 step 393 — attachment/baked alpha blend

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 391 gave prim faces the texture-alpha blend
switch and recorded the remainder plainly:
"attachment and baked avatar faces still blend by
colour alone". Survey confirmed both halves, and
that neither needed the prim path's machinery:

- Worn-mesh attachment faces blended only when the
  face colour alpha was below 0.99
  (`SyncedWorldScene`'s `materialFor` lambda). A
  sheer attachment texture, or a Bakes-on-Mesh face
  under an alpha layer, drew opaque with the alpha
  ignored.
- Baked system-body faces never blended
  (`blend = false` hardcoded). An alpha layer
  bakes its cut-out into the baked texture's alpha,
  so the parts it exists to hide drew as solid
  skin. (A fully invisible baked slot already hid
  its face outright; partial alpha was the gap.)

No provenance allowance is owed here, unlike
prims: attachment appearances come from the
attachment object's TextureEntry or a baked slot
resolved through it, baked faces from the baked
slots. No GLTF material governs either path today
and no media texture is ever resolved onto them,
so the legacy diffuse rule applies whole. If a
material-override path ever reaches attachments,
its alpha mode must gate this the way
`primFaceBlend`'s allowance gates prims — recorded
in `AvatarFaceBlend.kt`.

No per-frame swap pass is owed either: both draws
already rebuild their entity when the bound-texture
map changes (texture landing, preview mip
promoted, eviction dropping the entry, re-bake),
so the rebuild that binds a texture can decide its
blend. The one plumbing change: the scene passed
only the bare Filament `Texture` handle, dropping
`GpuTexture.hasAlpha`; it now passes the whole
uploaded texture. `GpuTexture` is a plain class, so
map comparison stays identity-based exactly as the
`Texture` map was — a resident texture is the same
object frame to frame, a promotion/eviction is a
new or missing one, and either rebuilds.

## What landed

- Pure `attachmentFaceBlend(colorAlpha,
  boundHasAlpha)` and `bakedFaceBlend(boundHasAlpha)`
  in `AvatarFaceBlend.kt`: colour alpha below 0.99
  still blends an attachment face on its own and
  stands whatever the texture does; a bound texture
  carrying alpha blends either face; unbound
  (downloading, failed, placeholder) falls back to
  colour alone / opaque, and the arrival rebuild
  switches.
- `WornMeshDraw` / `SkinnedAvatarMesh` take
  `Map<Int, GpuTexture>`, decide blend per face at
  build, pass it to `materialFor`, and count faces
  blending on texture alpha beyond colour
  (`textureAlphaBlendFaces`, exposed on the scene
  as `attachmentTextureAlphaBlendFaces` /
  `bakedTextureAlphaBlendFaces`, beside step 391's
  prim counter).
- `SyncedWorldScene` passes the whole `GpuTexture`
  for baked and attachment faces and forwards the
  decided blend to `unsharedFace`.

Recorded gaps, not faked: blending a whole baked
face is the classic diffuse-alpha granularity —
any non-opaque pixel blends the face, same as
prims since step 391; an alpha-mask/cutoff
treatment for baked faces belongs with the
MASK/PBR shader chunk if sorting artifacts ever
show on device. Other residents' avatar/attachment
faces are not drawn by these paths at all (the
wearer's own body/attachments only) — that gap
predates this step and is unchanged. Media
playback registration still owed.

No trunk change, no SEAM entry owed. Harness
section 447 (`tools/ProbeHarnessAvatarFaceBlend.kt`),
10 checks.

## Landing

Step landed Dec 15, 2026: remote
36e3a12dfc8f5fb9c7df632e330e45216cf61a17, tree
372689b6bfa0890ac7968b23ebb74f7bf293f3f6 verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify run 1 exit 0, "M2 verify OK", harness
section 447 (10 checks, all PASS), 5331 total;
Android compile and native host suites green in
the same run.
No vendored-trunk change, no SEAM entry owed.
UNVERIFIED-ON-DEVICE.
