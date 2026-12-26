# M6 step 866 — the scene's caches belong to their login

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed (`GpuTextures` stays vendored
byte-identical). No new wire.

## Survey

Step 865's candidate: the scene-internal caches across
the provider switch — sync diff, `lastEnvironment`, media
texture registry, nameplate signature — plus the
activity's `onDestroy` disconnect order.

Two parts already stand. The nameplate signature resets
inside `clearNameplates` (with the motion gate's baseline,
step 843), so plates redraw for a new login. And
`onDestroy` already releases the sound backend, parcel
music, and media decoders, then logs out bounded
(`LogoutRequest`/`LogoutReply`, the trunk's 5 s cap), then
cancels the region scope — the circuit cannot outlive the
activity and the avatar does not ghost. No change there;
the harness now pins the order.

The real set was everything the null-snapshot branch did
not clear. Step 865 made the scene's inputs per-frame
providers, so a re-login's snapshot now arrives — but the
caches built under the old login stood:

- **Drawn objects + sync diff.** A null snapshot (logout,
  disconnect, the gap before a fresh login connects)
  cleared water, sky dome, indirect light, and plates —
  and left every drawn prim and avatar standing in the
  sky, indefinitely. On re-login the sync diff behind
  them also stood: local ids collide across regions and
  an avatar's sync signature is constant, so the new
  region's object at a reused local id was judged "the
  same" as the old region's entity and only moved. The
  version throttle could likewise collide across logins.
- **Environment gate.** The null branch cleared the
  scene's `lastEnvironment` but not the sync's, so a new
  region whose environment content-equalled the old one
  reported `environmentChanged = false` and the scene
  never re-applied it: no water, no sky dome, no indirect
  light until the environment happened to move. Lighting
  and the skybox colour also kept the old region's values
  through the gap.
- **GPU texture registry.** `ensureGpuTextures` returned
  the standing registry forever, and the vendored
  registry binds its `TextureFetcher` at construction. A
  fetcher belongs to its login's caps and is cleared on
  disconnect, so after a re-login every new texture fetch
  went through the dead login — and the old login's media
  textures stayed resident in its registry.

## Fix

- `WorldSync.reset()` forgets the drawn diff, version
  throttle, environment gate, and stats whole. The prim
  geometry cache stands; it is keyed by shape alone.
- `SyncedWorldScene.clearWorldCache()` drops everything a
  standing snapshot built — drawn objects, sync diff,
  stats, water, sky dome, indirect light, applied
  environment, lighting and skybox colour back to the
  placeholder sky, nameplates and their presence
  signature. It runs on a null snapshot and on a snapshot
  provider identity change (one provider object per
  login, so a switch with no null frame between logins
  still clears), and is a no-op while nothing stands.
- The GPU registry retires on its fetcher's identity: a
  standing registry whose fetcher is not the standing
  login's is destroyed whole — media registry included —
  after the drawn faces bound to its textures clear, and
  rebuilt on the new fetcher. The avatar mesh, worn-mesh
  draw, and terrain detail rebuild/rebind from the fresh
  registry later the same frame, before anything renders,
  so no frame samples a destroyed texture. Asset
  textures are keyed by asset id and would stand across
  logins, but the registry cannot be re-pointed at a new
  fetcher without editing vendored code, so they
  re-fetch instead.

## Harness

Section 920, 10 checks (source-shape, the established
style): doc referenced, sync reset whole, provider
identity judged, null snapshot clears whole, drawn and
diff clear, environment resets, stats and plates reset,
fetcher identity judged, retire clears before destroy,
`onDestroy` order stands. Section 919's per-frame snapshot
check moved to the provider-read shape.

## First Quest run

Log out (or re-login as a different account) in VR: the
old region's objects leave with the logout instead of
standing in the sky; re-login into a region with the same
environment — water, sky dome, and indirect light apply
without waiting for the environment to move; textures and
media in the new login fetch and play through the new
login's caps, with no old media frame resident.
