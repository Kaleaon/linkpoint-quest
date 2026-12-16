# M6 — avatar appearance + animation store dispatch (step 385)

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## The gap

Survey after step 384 (profile pick/classified
detail verbs complete) compared the trunk's decoded
`Incoming` types against the region connect's
dispatch arms. Four decoded types had no arm and
fell into the else-drop: `TerrainLayer`,
`AvatarAppearance`, `SimulatorViewerTime`, and
`GenericStreaming`. Of those, `AvatarAppearance`
(Low 158) is the one with readers already waiting:
`SceneStore.applyAvatarAppearance` stands ready and
the baked-texture / attachment-face readers
(`BakedTextures`, `AttachmentFaceTextures`) resolve
from `store.avatarAppearance(...)` — but nothing
ever fed it, so they only saw what an avatar
object's own TextureEntry carried, never the
authoritative baked entry, visual params, or hover
height. Its sibling `AvatarAnimation` (High 20)
reached the sit-confirmation listener but likewise
never reached `SceneStore.applyAvatarAnimation`,
so the store's per-avatar animation set stayed
empty forever. No new wire, no trunk change, no
SEAM entry owed — the decode and the store both
stand vendored whole.

## What landed

- `AvatarStateDispatch.kt` (quest/session): the
  whole dispatch rule, pure of the circuit —
  `applyAvatarAppearanceMessage` /
  `applyAvatarAnimationMessage` land a message in
  the store whole and return true; a message
  naming the zero UUID names nobody, touches
  nothing, and returns false. The store owns the
  merge: authoritative TextureEntry merge, empty
  visual params keep the previous set, an unchanged
  animation set bumps no version, an empty
  animation list clears the set. Nothing is sent
  back — appearance and animation are the grid
  telling us, never a question to answer.
- RegionConnect: a new `AvatarAppearance` arm
  lands the message in `session.store`; the
  standing `AvatarAnimation` arm now lands the set
  in the store beside its listener, which is
  unchanged (sit confirmation reads the same echo
  as before). Store `clear()` on region change /
  disconnect already drops the state with the rest
  of the world.
- Harness section 439, 16 checks: appearance lands
  whole (baked entry, params, versions, hover),
  baked slot resolves from the dispatched state
  through the reader's own resolver, zero-UUID
  appearance/animation touch nothing, animation
  lands / unchanged bumps no version / empty
  clears, appearance↔animation preserve each
  other's state, empty params keep the previous
  set, unparseable TextureEntry still lands
  versions, two avatars independent, revision
  moves, clear drops state, source list/params
  copied not aliased.

## Still owed

First run on a Quest. The other undispatched
decoded types remain for later steps:
`GenericStreaming` (GLTF material overrides —
`parseOverridePayload` + `SceneStore.applyOverride`
stand ready, same shape as this step),
`SimulatorViewerTime` (sun/EEP clock), and
`TerrainLayer` (LayerData heightfield).

## Landing

Step landed Dec 15, 2026: remote
a4de12ccd9cee23ce21f9daa4a21844dbb76d854, tree
adeb4fda3c1dbee8ee6d24a132d0eba22b714524 verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: one run exit 0, "M2 verify OK", harness
section 439 (16 checks), 5220 total. No
vendored-trunk change, no SEAM entry owed.
UNVERIFIED-ON-DEVICE.
