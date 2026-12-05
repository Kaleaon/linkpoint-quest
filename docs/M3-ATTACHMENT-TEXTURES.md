# M3 — Attachment-face textures

Landed Dec 5, 2026 (UNVERIFIED-ON-DEVICE). The chunk the
mesh-draw and baked-textures chunks deferred: the wearer's
worn mesh attachments (mesh bodies / heads / clothing) now
wear their own textures — each ready attachment's faces
resolve from the attachment object's TextureEntry, fetch
over the region's GetTexture capability, and draw through
the trunk's `GpuTextures` upload with the entry's own face
appearance. A BoM face and a baked body face resolve to the
same UUID, so the texture downloads once for both.

## What lands here

**`AttachmentFaceTextures`** (`quest/session`,
shell-owned) — the resolver: for each READY entry in the
worn-mesh state whose object is still in the store and
carries a TextureEntry, each decoded face resolves through
the trunk's official rule
(`AvatarAppearanceResolver.resolveTexture` — a plain UUID
passes through, a Bakes on Mesh sentinel
(`IMG_USE_BAKED_*`) becomes the owning avatar's real baked
texture UUID from the `AvatarAppearance` state, then the
avatar object's TextureEntry, then the classic layer
fallback; `IMG_INVISIBLE` hides the face) and is requested
through the vendored `TextureFetcher` over GetTexture,
counted pending / failed (full-resolution decodes only — a
preview mip still counts as pending; the upload shows the
preview while the full decode runs). The face's appearance
is the trunk's `faceApp` rule (`TextureEntry.face
(faceIndex)` — the explicit face, else the entry default),
kept beside the resolved id so the draw colours the face
from the same entry the texture came from: a textured face
with the placeholder skin tone multiplied in would render
tinted, so the appearance rides the same resolution. A
BoM sentinel whose baked slot has not landed, a blank, or
an unset id keeps the placeholder — neither is a fetch. A
re-texture or a re-bake changes the resolved id, which the
draw sees as a new map and rebuilds on. A null fetcher (no
caps yet) leaves every resolved face PENDING; the fetch
starts on the first update after the caps land. An entry
with no TextureEntry, an object that left the store, or a
PENDING / FAILED entry resolves nothing — the draw falls
back to the placeholder for it, never a failure.

**`WornMeshDrawPlan`** — the plan carries the resolved
per-face map (`DrawnAttachment.faceTextures`, empty when
the resolver has not run for the entry). A hidden face
stays in the map with `hidden = true` so the draw can
skip it; the plan itself still lists the entry (its other
faces draw).

**`WornMeshDraw`** — one entity per planned attachment as
before, but the material is now one caller-owned instance
per face (`materialFor(faceIndex, appearance, texture)`):
the face's own appearance with its uploaded texture, built
through `WorldMaterials.unsharedFace` (the shared `face()`
cache keys on the texture's native object, and a destroyed
texture's replacement can recycle that native address — a
cached instance could come back bound to a dead texture;
the same hazard the baked-textures chunk fixed for the
body). A face with no resolved texture wears the avatar
placeholder appearance; a hidden face is not uploaded at
all, so it has no primitive. The entry rebuilds when its
asset id, its face map, or its uploaded textures change (a
texture landing, a preview mip promoted in place, a
re-texture) — the same rebuild rule the system body uses —
and the owned material instances are destroyed with the
entity on rebuild. A surviving entry still keeps its
uploaded faces while its transform and bone matrices
follow the live pose every frame.

**Scene + activity wiring** — `SyncedWorldScene` takes the
resolver and ticks it once per frame after the worn-mesh
tick, maps the resolved ids to Filament textures through
the same lazily-created `GpuTextures` as the baked
textures (one eight-uploads-a-frame budget across both
resolvers), and hands the per-entry per-face textures to
the draw alongside the plan. The activity builds the
resolver at login (`AttachmentFaceTextures(session) {
rc.textureFetcher }`) and nulls it on re-login, like the
baked-texture resolver. The texture fetcher is the same
one the baked chunk created — no new capability, no new
seed POST.

## What does NOT ride this path

- **Face UV transforms.** The face appearance carries
  repeat / offset / rotation from the TextureEntry and
  `unsharedFace` applies them (`uUvXform` / `uRotation`),
  but no face is re-laid-out against a different UV set —
  the decoded mesh's own UVs stand.
- **Other avatars.** Only the wearer's own attachment
  faces texture. Other residents still draw as the trunk's
  placeholder prim until their poses arrive (Layer 2).
- **Disk cache.** The texture fetcher still runs without
  a `DiskByteCache` — every session re-downloads its
  attachment textures. (The mesh fetch has the same gap.)
- **Layer 2.** The Linkpoint↔Linkpoint pose stream is
  still owed (base surface first); stock viewers do not
  see the wearer's tracked pose and the UI must not imply
  they do.
- **Nothing has seen a live signal.** No Quest, no runtime,
  no grid login in this run — the harness proves the
  resolution + fetch against a canned J2K fixture
  (`tools/j2k/tiny.j2k`, trunk test data at `b5d51ec9`,
  blob `8a8e935c0db7fd7534d673dd0a135063cf5ef353`), not
  the grid; whether the `prim.filamat` material actually
  shows an attachment texture on device is still a
  first-run-on-Quest verification item.

## Verification (host — no runtime, no headset)

- ProbeHarness section 34 (15 checks): a BoM sentinel
  resolves to the baked UUID (and the raw sentinel stays on
  the appearance); a plain texture passes through
  unchanged; the entry default applies when no face is
  explicit; a BoM sentinel with no baked texture keeps the
  placeholder; `IMG_INVISIBLE` hides the face instead of
  fetching; blank keeps the placeholder; the fetch goes
  READY over GetTexture (URL carries
  `texture_id=<uuid>`, `Accept: image/x-j2c`, decoded
  `TextureData` with real width / height / mip levels); a
  404 is FAILED with the error kept; no avatar is empty; no
  fetcher stays PENDING; a re-bake changes the id; the plan
  carries the resolved face texture; the plan carries the
  hidden face; the plan without a face state keeps the
  placeholder; PENDING entries and entries without a
  TextureEntry resolve nothing. The READY check uses a
  gated fake (the section-31 lesson: a live fake's instant
  response can win the race to READY inside the first
  update).
- `hidden_files/verify.sh` green: 589 harness checks,
  Android compile clean, NDK compile (real + stub), host
  C++ tests.
