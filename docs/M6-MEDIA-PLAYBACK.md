# M6 step 404 — media playback resolution (ObjectMedia fetch + impl registry)

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Media playback was the recorded next chunk after
the reflections cubemap (403). What already
stood:

- Parcel media: audio plays (steps 185/186,
  `VrParcelMusic` + `ParcelMusicPlayer`, user
  PLAY/PAUSE override); video/page parcel media
  reads "VIDEO - NOT PLAYED" and plays nothing.
- Object media (MoaP): the trunk model whole and
  vendored — `ObjectMedia` (capability payload,
  `x-mv:` version parse, per-face entries,
  viewer-local media texture ids),
  `ObjectMediaPlayback` (the impl state machine:
  auto-play three-way AND, texture sizing,
  plugin resolution, whitelist/perms, frame
  shape), `SceneStore.applyObjectMedia` (the
  sink), the prim texture feed's resident-only
  Media case (step 390) and the `GpuTextures`
  media registry (dirty-rect upload, 30 s idle
  prune). The seed fetch already asks for the
  `ObjectMedia` + `ObjectMediaNavigate`
  capabilities (`Caps.WANTED`).

The gap: **nothing called any of it.** Survey
of trunk main `b985a099` (code search:
`applyObjectMedia` has no caller outside the
store and its tests) and of this shell found
the same hole both sides — an ObjectUpdate's
`x-mv:` media-version string was decoded into
`SimObject.mediaVersion` and dropped, so
`mediaEntries` / `mediaTextureIds` stayed empty
forever, no impl registry existed, no frame
could ever be submitted, and the media face
case in the resolver only fired through a GLTF
material (media on a plain legacy prim — the
common MoaP shape — resolved to its diffuse
texture unconditionally).

Actual video/web decode (WebView for text/html,
MediaPlayer/ExoPlayer for video — the trunk
model's own "device-gated, NOT built here" note)
is not genuinely workable in one source-only
step on this VM: no Quest hardware, and a
decoder wired blind would be exactly the faked
playback this loop refuses. So this step lands
the largest honest chunk in front of it:
**resolution** — fetch, registry, policy, face
switch, frame seam — so the decoder chunk only
has to produce frames. Until it lands, no impl
reaches PLAYING and every media face keeps its
diffuse texture: resolved and ready, never
presented as playing.

## What landed

- `quest/session/ObjectMediaFetch.kt`: the
  capability caller. `ObjectMediaFetchTracker`
  (fetched / in-flight / retry-after per object;
  due = parseable announced version strictly
  newer than last fetched — the viewer's
  `isNewerVersion` rule — at most 8 started per
  snapshot, failures retry after 30 s, a newer
  announcement supersedes) and
  `ObjectMediaFetch.fetch` (POST
  `{object_id, media_version}` — the vendored
  `ObjectMedia.requestPayload` shape — LLSD both
  ways, `ObjectMedia.parseResponse`, stale
  replies older than the request dropped,
  null on any failure, the GroupMemberData
  idiom). Media URLs are user content: never
  logged; `redactedMediaUrl` keeps scheme +
  host only for diagnostics.
- `RegionConnect`: `objectMediaCapability`,
  the tracker, started/landed/failed counters,
  `requestObjectMedia` (due fetches on the
  connect scope, landing through
  `ViewerSession.applyObjectMedia`), the
  session hook wired when the caps land and
  cleared with the circuit (tracker too — the
  versions were the old region's).
- `quest/render/MediaPlaybackPlan.kt`: the pure
  impl-registry step. One impl per (object,
  face) with both an entry and a real media
  texture id; entry sync through the vendored
  `onEntryArrived` (navigate only auto-playable
  on a new impl or URL-changed on a loaded one);
  no-URL entries unload; oversize entries
  (>2048) rejected never clamped (standing impl
  keeps its previous entry); auto-play the
  three-way AND; plugin by scheme (data:/file:/
  about: web, libvlc: video, http/https UNKNOWN
  for the decoder's HEAD probe — never guessed).
  `playingFaces` (local id + face) and the
  signature fold ride the plan.
- `ViewerSession`: the registry stepped in
  `snapshot()` (fetch hook asked every snapshot,
  cheap through the tracker), the two auto-play
  settings at the trunk's settings.xml defaults
  (both on, named values — no settings rows in
  this shell yet, recorded), `applyObjectMedia`,
  and `submitMediaFrame` — the seam the trunk
  model names: first frame moves LOADING →
  PLAYING, frames queue bounded (64, oldest
  drops counted) and drain into the snapshot.
  Registry + queue drop on clearWorld/disconnect.
- Face switch (the trunk's `switchTexture`
  rule): `resolvedFaceAppearance` takes
  `mediaPlaying`; only a PLAYING face samples
  its media texture, on the legacy path too;
  unplayed media leaves diffuse/material
  standing. `WorldSync` folds playing faces into
  the object signature, so playback starting or
  stopping rebuilds the drawn object that frame.
- `SyncedWorldScene`: queued frames upload
  through `GpuTextures.updateMediaFrame` before
  the sync (a face switching to PLAYING already
  has its first frame resident), idle media
  textures prune on the viewer's 30 s rule,
  `mediaFramesUploaded` / `mediaTexturesResident`
  counters.

No trunk file changed and nothing new vendored:
the model was already here, this step is its
caller. SEAM.md records the provenance note
(trunk main has no caller either — this shell
is ahead of the trunk here, not diverged from
it).

## What is NOT here (recorded, not faked)

- **The decoder.** No WebView/MediaPlayer frame
  source: impls resolve, auto-playable ones sit
  LOADING, and no face switches until a decoder
  submits frames through `submitMediaFrame`.
  That is the next media chunk; it also owns
  volume/controls UI, the HEAD probe that
  resolves UNKNOWN plugins, navigation
  (`ObjectMediaNavigate` is already wanted by
  the seed fetch), and first-click interaction.
- **Parcel video.** Still "VIDEO - NOT PLAYED"
  (step 186); it shares the decoder chunk.
- **Auto-play settings rows.** The two flags
  stand at trunk defaults in the session; a
  settings chunk can flip them. Entry auto_play
  still gates every impl meanwhile.
- **Alt-image / controls rendering** from the
  entry (`altImageEnable`, `controls`): carried
  in the entry, not drawn — decoder/UI chunk.

Harness section 458
(`tools/ProbeHarnessMediaPlayback.kt`),
12 checks.

## Landing

Step landed Dec 16, 2026: remote
ce1b742afaf3ad56ca62e38c651bd69eb64cc4ed, tree
f2a32a3e0b2ea8b070ce613bced970645ddc20d6 verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: run 1 section 458 all PASS with two
older resolver checks failing on the deliberate
playing-only semantics (updated to pass
`mediaPlaying = true`); run 2 one unrelated
texture-fetcher connect flake (the documented
load-flake class); run 3 exit 0, "M2 verify OK",
5452 total. UNVERIFIED-ON-DEVICE.
