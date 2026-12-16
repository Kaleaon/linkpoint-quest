# M6 step 394 — terrain heightfield decoder

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey (and a correction)

Step 392 retained the LayerData stream on the
claim that "no terrain heightfield decoder exists
in the trunk". That claim was wrong. The trunk has
one: `core/terrain/TerrainDecoder.kt` (LayerData
patch decompression — per-patch header, run-length
coded quantised DCT coefficients in zig-zag order,
dequantisation, 16x16 inverse DCT; `LAYER_LAND =
0x4C`, 16x16 patches, 16x16 patches per region)
with `BitReader.kt` (the LayerData bit order, plus
the `BitWriter` test inverse) and the 256x256
`Heightmap` in the decoder file. The flat viewer's
session already feeds it: on `Incoming.TerrainLayer`,
`TerrainDecoder.decode(m.data).patches.forEach(
heightmap::put)`, catching `IllegalArgumentException`
so a damaged packet keeps what arrived before.
Trunk tests exist too (`TerrainTest.kt`, round-trip
through a test-fixture encoder). Step 392's survey
searched the vendored subset in this repo, not the
trunk — recorded here so the next survey looks
upstream first.

Provenance, honestly: the local android-seed is a
single import commit (`df950a1`, "Import
android-kotlin from React-Linkpoint @ 67ea26df"),
a snapshot, not current Linkpoint-Android main;
whether upstream main has moved these files since
is unverified from here. The base-seed commonMain
copies differ only in multiplatform spellings
(`Float.fromBits`, atomicfu lock vs `@Synchronized`).
Quest is JVM/Android, so the android copies vendor
byte-identical: `BitReader.kt` blob
`ca8d0bb11975bc92ba484a7041426eef1c27c530`,
`TerrainDecoder.kt` blob
`12a6cffd5c0c8bafbb9e11b6b774e2394ee63569`
(pins in docs/SEAM.md, asserted by the harness).
`TerrainComposition.kt` (detail-texture blending)
is deliberately not vendored yet — it belongs with
the terrain render chunk, not the decoder.

## What landed

- Vendored byte-identical into
  `app/linkpoint/core/terrain/`: `BitReader.kt`,
  `TerrainDecoder.kt` (with `TerrainPatch` and
  `Heightmap`). No constant re-derived, no edit.
- Pure shell `TerrainHeightfield.kt`
  (quest/session): owns the trunk `Heightmap` and
  keeps one invariant — the grid is always exactly
  the decode of the store's retained prefix in
  arrival order. `applyRetained` decodes one
  retained chunk; `replay(store)` rebuilds whole
  from the retained stream and must agree.
  Counters: decoded chunks/patches, damaged chunks
  (decoder rejected whole — its earlier patches are
  lost with it, as in the trunk; the decoder throws
  rather than returning partial patches), non-land
  chunks (payload header type governs, as in the
  trunk, not the message's outer type byte).
  `isCompleteTerrain` requires every patch present
  AND the stream whole: a full grid built from an
  overflowed prefix, or with a damaged chunk, is
  never claimed complete.
- `ViewerSession` owns it beside the store:
  `applyTerrainLayer` decodes only when the store
  retained the chunk; a chunk past the 4 MiB cap
  is counted, not retained, deliberately not
  decoded, and marks the heightfield a prefix
  (`noteStreamOverflowed`). Cleared on `clearWorld`
  and `disconnect` with the store. RegionConnect's
  arm and class doc updated to match; nothing sent
  back, nothing renders from the grid yet.
- `TerrainLayerStore.chunks()` — every retained
  chunk in arrival order (copies), the replay
  stream; step 392's stale "no decoder" doc lines
  corrected in place.
- Harness section 448
  (tools/ProbeHarnessTerrainDecoder.kt), 16 checks:
  both SEAM blob pins, flat-patch vector built with
  the vendored BitWriter in the decoder's own
  format (header + immediate end-of-block, heights
  exactly dc + range/2), session landing, same-cell
  overwrite order, non-land counted, truncated and
  bad-patch-size damaged with prior terrain kept,
  replay agreeing with incremental, empty replay,
  overflowed replay as prefix, full-grid-from-prefix
  refusing completeness, clearWorld/disconnect
  drops + refusal, empty payload never reaching the
  decoder, copyMatrix permutation. The seed path is
  threaded through `rowFitSectionChecks(seed)` for
  the blob pins (main is at the JVM class limit).

## Still owed

First run on a Quest. Next terrain chunks: a
terrain mesh/render path over the heightfield
(with `TerrainComposition` vendored then, and the
RegionHandshake terrain detail/start-height fields
the shell still does not read). PBR shader chunk
(MASK cutoff/slots/UV) and media playback remain
recorded gaps. Asset Blacklist only if Joe wants it.

## Landing

Step landed Dec 15, 2026: remote
4ab684019bb16371111a7ff92d5abd8efa0370aa, tree
f6e8e7ed815edb2c1f4e1227ec75f1679e70ec7b verified
local = remote,
sync gate OK, 422 ref-create standing, patch_ref
200, head re-read separately. Verify: run 1 exit 0,
"M2 verify OK", harness section 448 (16 checks),
5347 total. Vendored-trunk change: SEAM entry
added. UNVERIFIED-ON-DEVICE.
