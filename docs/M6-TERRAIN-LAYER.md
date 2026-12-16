# M6 step 392 — TerrainLayer dispatch + store

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 387's undispatched-inbound survey left one
decoded `Incoming` type with no RegionConnect arm:
`TerrainLayer` (LayerData, High 11). Re-surveyed
this step: the vendored trunk decodes it whole in
`Messages.kt` (`Msg.LayerData -> TerrainLayer(t,
r.bin2())` — a U8 layer type plus a Variable-2
payload), `Wire.kt` carries `LayerData = high(11)`,
and nothing in the shell referenced `TerrainLayer`
at all — every terrain chunk fell into the
else-drop and the shell retained no terrain data.
No terrain heightfield decoder or terrain renderer
exists in the trunk or the shell to consume it, and
no layer-type table exists in the trunk to name
the raw type byte from. So this step is dispatch +
store, honestly — not decoding, not rendering,
and no invented layer-type names.

## What landed

- Pure `TerrainLayerStore.kt` (quest/session):
  bounded ordered retention of one region's decoded
  LayerData chunks. LayerData is a stream of
  compressed patches per layer type, not a whole
  heightfield per message, so latest-chunk-only
  would silently discard earlier patches and could
  never reconstruct the terrain; the store instead
  retains the chunk stream per raw layer type in
  arrival order (bytes copied, global sequence,
  arrival wall-clock anchor) for the future decoder
  to replay. Retention caps at 4 MiB across types:
  past the cap the store stops retaining and sets
  `overflowed` — the retained chunks stay an honest
  prefix, never a silently holed middle — while
  received message/byte counters keep counting.
  Empty payloads and types outside the U8 wire
  range touch nothing. `version` bumps whenever
  the retained set changes. Readers get copies,
  never the retained bytes.
- The shell `ViewerSession` owns it:
  `terrainLayers` plus
  `applyTerrainLayer(message, receivedAtMs)`
  (refused after disconnect). It clears on
  `clearWorld` AND `disconnect`, like the
  viewer-time clock: terrain patches are
  per-region, and a stale region's stream must
  never replay as the new one's.
- RegionConnect: a new `TerrainLayer` arm beside
  `SimulatorViewerTime`, anchored with the existing
  injected `retryClock()` wall clock. Nothing is
  sent back. The class doc's "terrain not here
  yet" now names the precise remainder.
- Harness section 446
  (tools/ProbeHarnessTerrainLayer.kt), 18 checks:
  retain whole with anchor, per-type arrival order,
  types kept apart, unknown type reads empty,
  empty/out-of-range touch nothing, copies in and
  out, version bumps, past-cap counting without
  retaining, no holes after overflow, exact-cap
  retained, clear resets counters/sequence and is
  version-quiet when untouched, session landing,
  clearWorld and disconnect drops + refusal.
- No trunk change, no SEAM entry owed.

## Still owed

First run on a Quest. The next terrain chunk is
the heightfield decoder itself (LayerData patch
decompression into a height grid, replaying this
store's retained stream — with the `overflowed`
prefix caveat), then a terrain mesh/render path
and the RegionHandshake terrain detail/start-height
fields, which are decoded but still unread by the
shell. Attachment/baked face texture-alpha blend
and the PBR shader chunk (MASK cutoff/slots/UV)
remain recorded gaps. Asset Blacklist only if Joe
wants it.

## Landing

Step landed Dec 15, 2026: remote
96119a4e8515bb4b647f8f4c84a3d555ff379c6a, tree
8bcf744a1382036f050f95e813f4cc0ae8e162df verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: run 1 exit 0, "M2 verify OK", harness
section 446 (18 checks), 5321 total.
No vendored-trunk change, no SEAM entry owed.
UNVERIFIED-ON-DEVICE.
