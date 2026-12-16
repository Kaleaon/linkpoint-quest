# M6 step 386 — GenericStreaming GLTF material-override dispatch

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 385's undispatched-inbound survey named four
decoded `Incoming` types with no RegionConnect arm:
`TerrainLayer`, `AvatarAppearance`,
`SimulatorViewerTime`, `GenericStreaming`. Step 385
landed `AvatarAppearance` (+ the store half of
`AvatarAnimation`); this step takes
`GenericStreaming` (High 31), whose only handled
method is 0x4175, the GLTF material override. Both
halves stood ready in the vendored trunk —
`parseOverridePayload` (LLSD Notation/binary
`{id, te, od}`, faces capped at `MAX_TES`) and
`SceneStore.applyOverride` (per-face override cache,
wholesale face-map replace, cached before the object
is known) — but with no dispatch arm every override
the grid sent fell into the else-drop and the cache
stayed empty forever. `overridesFor` still has no
renderer reader; that consumption is a later chunk —
this step makes the data land, the same shape as
step 385 landing appearance state for its readers.

## What landed

- Pure `GenericStreamingDispatch.kt` (quest/session):
  `applyGenericStreamingMessage(store, message)`
  returns true only when a 0x4175 payload lands in
  the store whole. A method other than 0x4175, an
  empty payload, a payload the parser rejects (not
  an LLSD map, no `id`, no `te` array, truncated),
  or local id 0 touches nothing and returns false —
  a malformed wire payload must never take the
  circuit loop down. The store owns the merge: the
  face map is replaced wholesale (unlisted faces
  nulled), an empty face list lands as an empty map
  (the grid cleared every override), and the entry
  is cached even before the object is known.
  Nothing is sent back.
- RegionConnect: a new `GenericStreaming` arm beside
  `AvatarAppearance` lands the message in
  `session.store`. Store `clear()` on region change
  / disconnect already drops the overrides with the
  rest of the world.
- Known trunk limit, recorded not papered over:
  `parseOverridePayload` carries the object id as an
  `Int` while store local ids are U32 `Long`s, so an
  id above 2^31 would sign-extend in `applyOverride`
  and miss its object. Simulator local ids are small
  in practice; widening the trunk payload type is a
  later chunk.
- Harness section 440, 16 checks: override lands
  whole (faces, factors, version bump), notation
  payload lands the same, unknown method / empty /
  unparseable / no-id / no-te / local-id-zero touch
  nothing, second payload replaces wholesale, empty
  face list clears, face without an `od` entry gets
  a default override, two objects independent,
  caches before the object is known, `MAX_TES`
  ceiling, clear drops state, a rejected payload
  after a landed one keeps the landed map.

## Still owed

First run on a Quest. The other undispatched
decoded types remain for later steps:
`SimulatorViewerTime` (sun/EEP clock) and
`TerrainLayer` (LayerData heightfield). The
renderer reader for `overridesFor` (applying cached
overrides to drawn faces) is likewise a later chunk.

## Landing

Step landed Dec 15, 2026: remote
13d681a9724136d4488c7c94538360eba05f959a, tree
7ba199fa78210199e1e018f8b18e06b3c5fbd625 verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: run 1 SIGTERM-interrupted during the native
quad suite (harness + Android compile already green,
all 16 new checks PASS), run 2 exit 0, "M2 verify
OK", harness section 440 (16 checks), 5236 total.
No vendored-trunk change, no SEAM entry owed.
UNVERIFIED-ON-DEVICE.
