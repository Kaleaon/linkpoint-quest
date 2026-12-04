# M2 session feed — `ViewerSession` → `WorldSnapshot` provider (Dec 4, 2026)

The eighth M2 step, and the one that connects the login to the
world: the activity creates a `ViewerSession` from a successful
core login, the session owns the trunk's scene store, and the
renderer pulls its snapshots from the session's provider. Until
this step the scene drew the sky (the provider was null); now a
logged-in session feeds it real snapshots — still the sky
on-device, because no simulator circuit is open yet (see
below).

## What landed

- **Shell-owned `ViewerSession`** (`quest/session/ViewerSession.kt`,
  pure Kotlin, no Android imports): created from
  `CoreLoginResult.LoggedIn` (avatar name + agent id), owns the
  trunk `SceneStore`, exposes `snapshotProvider`, and carries a
  `CONNECTED` / `DISCONNECTED` lifecycle. `process(Received)`
  feeds raw simulator messages into the store (the trunk's
  `ObjectDecoder` path) and returns the local ids the viewer
  should request in full; `applyEnvironment` records the
  region's environment sample; `disconnect()` clears the store,
  drops the environment, and nulls the provider. The session
  cannot be re-connected — log in again for a new one. No
  credentials live here (the session id / circuit code from the
  login reply are the region-connect step's; the agent id is a
  UUID string, not a secret).
- **Snapshot contract** (`ViewerSession.snapshot()`): the
  store's objects with their WORLD transforms resolved
  (`SceneStore.worldTransform` — linkset parents composed, per
  the trunk's `syncObjects` discipline and the `WorldSnapshot`
  contract in `WorldSync.kt`), at the store's version, plus the
  stored environment. An object whose parent chain is broken
  (parent not yet seen) is left out until its parent arrives —
  it has no placeable position, and the sync must never draw it
  parent-relative. `ownAvatar()` finds our avatar object by
  agent UUID for the avatar steps.
- **Activity wiring** (`QuestVrActivity`): on login success the
  activity creates the session and reports "world feed ready
  (no region connected yet; objects arrive with the sim
  circuit)"; Enter VR passes `viewerSession?.snapshotProvider`
  into `SyncedWorldScene` (null before login — the scene draws
  the sky, as before).
- **Vendored byte-identical at trunk head `e5839404`** (pins in
  docs/SEAM.md, asserted by the harness): `SceneStore` +
  `ObjectDecoder` + `AvatarAppearance` + `GltfMaterial`
  (material overrides) + `AttachmentPoint` + the wire layer
  `Wire` (`Msg` / `WireReader` / `WireWriter` / `PacketCodec`)
  + `Circuit` (`Received` + the UDP circuit) + `Messages`
  (message builders incl. `Outgoing` / `completePingCheck`).
  The store's `process(Received)` path is why all eight land
  together — each file's closure was audited before vendoring
  (see SEAM.md); none imports any Android type. The trunk's
  `Models.kt` blob at this head is unchanged, so `Messages`'s
  model imports resolve against the already-vendored file.
- **`WorldSnapshotProvider` moved** from `SyncedWorldScene.kt`
  (Android sources) into pure `WorldSync.kt`, so the harness
  can compile the session. The scene's behaviour is unchanged.

## What is NOT here yet

- **No circuit is opened.** `Circuit` is vendored so the
  region-connect step has it, not so this step uses it. Until
  the circuit lands, the store only changes when a feed calls
  `process` — on-device the scene still draws the sky, never a
  faked world. The region connect (login reply → region
  handshake → `Circuit` → live `Received` flow) is the next M2
  chunk.
- **No environment sample yet.** `applyEnvironment` exists and
  is harness-tested; the fetch that fills it (region
  environment caps / handshake) lands with the region connect.
- **No texture / mesh fetchers.** The sync keeps counting those
  as pending, per docs/M2-WORLD-SYNC.md.

## Contract

- Snapshots carry world positions only — never
  parent-relative. A broken chain excludes the object; the
  store version still bumps, so the next snapshot re-includes
  it once the parent arrives.
- A truncated or malformed message is dropped by the decoder
  (empty need, no object) — but the store still bumps its
  version on every message in the object set (the trunk's
  `process` increments after the decode loop, dropped or
  not), so the next snapshot re-syncs with unchanged objects.
- `process` after `disconnect` is ignored; a dead session
  takes no more world.
- Nothing is faked: an empty store snapshots as an empty world
  (version 0), and the scene draws the sky.

## Verification

`hidden_files/verify.sh`, exit 0, "M2 verify OK" (one fix
needed — see below):

- Harness **279 checks, 0 failures** (was 251; +28 feed
  checks). The feed checks encode REAL simulator bytes with
  the vendored `WireWriter` and drive them through
  `ViewerSession.process`: Full ObjectUpdate ingests a prim
  (position / pcode / scale), an avatar decodes as an avatar
  and is found by `ownAvatar()`, a linkset child resolves to
  its world transform, a broken chain is dropped until the
  parent arrives, terse motion moves an object (and asks for
  full when the object is unknown), Kill removes, Cached asks
  for full ids, unknown ids and truncated bodies are dropped,
  the environment applies, disconnect clears and nulls, and a
  session snapshot drives `WorldSync` to a real create.
- Android compile clean (one pre-existing warning: Filament
  1.81.0 deprecates the `Texture.PixelBufferDescriptor`
  constructor used for the 1×1 white texture — cosmetic, left
  as-is).
- NDK compile clean (real + stub).
- Host probe 5/5 stub + 4/4 real; host session 12/12 stub +
  14/14 real; host swapchain 17/17 stub + 18/18 real; host
  copy 22/22 stub + 23/23 real; host frame 19/19 stub + 20/20
  real.
- No SDK downloaded; disk 52 GB free (below the 55 GB floor)
  — source-only work. Gradle never invoked. Nothing has run on
  a Quest.

## Verification fixes

- `WorldSnapshotProvider` moved from `SyncedWorldScene.kt` to
  pure `WorldSync.kt` (the harness compile has no android.jar;
  the interface is the sync's contract, so it belongs with the
  sync).
- The truncated-body check's first expectation was wrong, not
  the code: it asserted the store version stays put on a
  dropped message, but the trunk's `process` bumps the version
  on every message in the object set. The check now asserts
  the real contract (empty need, no object, version +1).

## Transport note (fetching)

`gh.py` (PAT surrogate) flapped intermittently this run — an
SSL handshake timeout, then 401 "Bad credentials", then 200s
again on identical calls. The eight files were fetched from
`raw.githubusercontent.com` (no auth) through the egress
proxy instead, with each SHA verified against the recursive
tree by `git hash-object` before copying in. A failed fetch is
a transport failure, not evidence the file changed; retry, do
not re-pin. See SEAM.md's Re-sync note.
