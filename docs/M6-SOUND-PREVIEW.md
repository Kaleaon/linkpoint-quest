# M6 step 181 — play a sound from the inventory view

Dec 9, 2026 (remote e4d9f0da). The one inventory kind no wear branch
claimed after the texture (step 180): a tap on a
sound row answered "NOT WEARABLE", while every other
kind opened, wore, played, gestured, read, teleported,
profiled or previewed — and the stock viewer plays a
sound on double-click in inventory, so a wearer
holding a sound had no way to hear what it is from
the inventory view at all. A sound is a noise in the
inventory; a viewer that cannot play it makes the row
a blind label. This step plays it from the tap.
Still UNVERIFIED-ON-DEVICE: first run on a Quest.

## What landed

- The vendored trunk audio closure
  (`core/audio/`, byte-identical, blob-pinned in
  docs/SEAM.md — trunk head `fe51689d`, the head the
  notecard parser carries): `SoundFetcher.kt` (the
  ViewerAsset `?sound_id=` fetch, Ogg Vorbis checked
  by `OggInfo`, size-limited LRU cache) +
  `OggInfo.kt` (the Vorbis identification header and
  the length from the last page's granule position) +
  `SoundScene.kt` (the 3D mixer over the simulator's
  SoundTrigger / AttachedSound / Preload events, with
  its `SoundBackend` interface) + `SpatialAudio.kt`
  (the listener + the inverse-distance / pan model) +
  `SoundEvents.kt` (the Trigger / Attached /
  GainChange / Preload shapes). The scene is vendored
  but undriven — the world sounds are the next chunk,
  not this one — because the backend implements the
  scene's `SoundBackend` interface, and the interface
  lives in the scene's file.
- The ported backend
  (`quest/audio/AndroidSoundBackend.kt`): the flat
  viewer's SoundPool backend, ported field-for-field
  apart from its package (`app.linkpoint.viewer.audio`
  → `app.linkpoint.quest.audio`, the one-line
  difference, blob-pinned in docs/SEAM.md) — one
  sample per sound, one stream per channel, left and
  right volumes set independently, the end of a
  one-shot scheduled from the Ogg header's length and
  reported through `onFinished`.
- The model (`quest/xr/VrSoundPreview.kt`):
  `isSoundItem(item)` (asset type 1, keyed on the
  asset type alone, never the folder: the Sounds
  folder is where the grid files them, but a misfiled
  sound — or one in a subfolder the wearer opened —
  is still a sound, and the preview needs only the
  asset id) + `SOUND_PREVIEW_CHANNEL` (0 — the
  scene numbers its channels from 1 up, so the
  preview never collides with a world sound when the
  scene is wired later) + the `SoundPreviewState`
  machine (IDLE / LOADING / PLAYING / FAILED: a tap
  starts from idle, a tap on the sound already
  playing stops it, a tap on a different sound while
  one plays or loads re-targets, a re-tap after a
  failure retries the fetch) + `statusLine()` (the
  playing line names the sound, "LOADING..." while
  the fetch is in flight, "COULD NOT LOAD" when it
  fails).
- The fetch (the texture preview's tick, M6 step
  180): the sound arrives over the region's
  `ViewerAsset` capability through the trunk's
  `SoundFetcher` — the activity owns one fetcher,
  long-lived across connects, reading the live
  region's capability through its supplier, the flat
  viewer's SoundController shape (one fetcher, the
  capability changing per region) — request once
  (the fetcher dedups), peek each frame in the pixels
  provider's tick, so the sound starts the frame its
  bytes decode. The tick rides the top of the
  provider, not the inventory branch: the preview has
  no panel of its own, so its tick must run whichever
  sub-view is up — a notecard reader opened while the
  sound loads must not strand it LOADING. A failed
  fetch marks the preview failed, so the status reads
  COULD NOT LOAD instead of retrying every frame —
  the failure clears on re-tap, gated by the
  fetcher's own 30 s retry-after.
- The activity wiring (`QuestVrActivity.kt`): the
  `wearItem` branch before the wear dispatch, beside
  the texture's — a sound row calls
  `playSound(item)`, which plays the sound once,
  flat, left and right at full volume (the stock
  viewer's inventory preview is not positioned in
  the world), failing at once with "NO ASSET ID" for
  a sound with no asset id, "NOT CONNECTED" with no
  region connect, and "NO VIEWERASSET CAPABILITY"
  when the caps map carries no ViewerAsset (the
  texture's "NO GETTEXTURE CAPABILITY" idiom). The
  play stops the channel first, every time: the
  preview rides one channel, and the backend's play
  over a channel whose one-shot finish is still
  scheduled would let the stale finish drop the new
  sound (the flat backend's channel-reuse gap — the
  scene never reuses a channel, so it never meets
  it — and the stop rides every start). The arms
  still win over it: `wearItem` is only reached when
  DELETE, MOVE, COPY, GIVE, RENAME and NEW FOLDER
  are all disarmed, so a tap on a sound while an arm
  is latched does the arm's action and never plays.
  The preview stops with the chat panel and on a
  fresh login, the notecard reader's rule, and the
  backend is released in onDestroy. The finish
  callback flips only the volatile state — it fires
  on the main thread, and the inventory status line
  stays loop-thread only, cleared by the tick the
  next frame.

## What the wearer sees

- A tap on a sound row in any folder plays it once,
  flat, at the wearer's volume — with the inventory view's
  status line reading "PLAYING <name>" while it
  plays and clearing when it ends.
- While the sound fetches, the status reads
  "LOADING..."; a failed fetch reads "COULD NOT
  LOAD", and the status line names the miss ("NO
  ASSET ID", "NOT CONNECTED", "NO VIEWERASSET
  CAPABILITY"). A failed fetch retries on re-tap — a
  tap on the row re-asks, the profile's retry rule —
  so no RETRY button rides this view.
- A tap on the sound already playing stops it, so a
  long sound has a way to end before its bytes run
  out; a tap on a different sound stops the old one
  and starts the new one — one sound at a time,
  never two over each other.
- A sound row tapped while DELETE, MOVE, COPY, GIVE,
  RENAME or NEW FOLDER is armed does the arm's action,
  never a preview.

## Honesty rules (all harness-checked)

- Only asset-type-1 items are sounds: a folder
  could hold other kinds (a misfiled item, a
  subfolder's link), and those never play — a tap on
  one reaches the wear dispatch, never the preview.
- The folder is not part of the rule: a sound in any
  folder plays. The Sounds folder is where the grid
  files them — the inventory view is the way to a
  misfiled one.
- The sound is the fetched asset, never a placeholder:
  the status reads LOADING... until the bytes land,
  and a fetch that fails reads COULD NOT LOAD — a
  sound that never arrives never plays another
  sound's bytes.
- The fetch asks the ViewerAsset capability with
  `sound_id=<asset id>` and `Accept: application/ogg`,
  and asks once: a second request for the same sound
  sends no second GET.
- The Ogg check is the gate: a non-Ogg answer never
  reaches the speakers — the fetcher throws on it,
  and the preview reads COULD NOT LOAD.
- A tap on the sound already playing stops it, and a
  tap on a different sound re-targets — the state
  machine pins both, so the preview is one sound at
  a time by construction, not by the wearer's
  discipline.
- The preview rides channel 0, below the scene's
  channels (which start at 1), so a world sound
  wired later never steals the preview's channel.

## What is NOT here

- No world sounds: the simulator's SoundTrigger /
  AttachedSound / Preload events are decoded by the
  vendored trunk but nothing plays them yet — the
  region stays silent until the world-sounds chunk
  wires the session's sound events through the
  vendored `SoundScene` to this same backend. The
  preview is the inventory half only.
- No SoundWAV preview: a tap on a WAV row (asset
  type 16) still answers "NOT WEARABLE" — the
  fetcher is Ogg-only by the flat viewer's own
  design, so a WAV fails the Ogg check. The WAV path
  is a flat-viewer gap, not a Quest one.
- No sound settings: the preview plays at full
  volume — the shell carries no soundOn / soundVolume
  yet, so there is no mute and no volume to turn
  down. The flat viewer's AudioSettings is the later
  chunk — landed as step 183 (docs/M6-AUDIO-SETTINGS.md):
  the SOUND view on the login panel now carries sound
  on/off + volume, and the preview plays flat at the
  wearer's volume (a tap with sound off is refused
  with "SOUND OFF").
- No loop, no 3D placement, no stop button: the
  preview is one flat play per tap, and the tap
  itself is the stop. A looping world sound rides
  the scene, not this preview.
- No wire change: the fetch is the trunk
  `SoundFetcher` over the region's ViewerAsset
  capability, the backend is the flat viewer's own,
  and no new panel geometry is owed — the preview
  has no panel, only the inventory view's status
  line.
