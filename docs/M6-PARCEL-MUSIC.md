# M6 step 185 — parcel music from VR

Dec 9, 2026 (remote 5a35ecefa717fa69ee478ce838643efc9b32bb6c). The sound view carried music in its model and its store
since step 183 — `musicOn` / `musicVolume`, the flat defaults true / 0.6, the flat
key names — and the MUSIC row said NOT HERE YET, because there was no player
behind it. A parcel in Second Life has a music stream: the parcel's MusicURL,
played while the wearer stands in the parcel, and parcel media — an audio stream
the simulator starts, pauses, seeks and unloads by command. The flat viewer
plays both through its `ParcelAudioPlayer` (two `StreamPlayer`s, one per stream),
and this step ports that rule field for field: the parcel's music stream plays
while connected and music is on, the audio-only parcel media plays on the
simulator's command, and the MUSIC row on the sound view is live — the toggle,
the music-volume steppers, the percent, and a description naming the stream's
state. The wearer can finally hear the parcel.
Still UNVERIFIED-ON-DEVICE: first run on a Quest.

## What landed

- The model (`quest/xr/VrParcelMusic.kt`, pure Kotlin): the flat viewer's
  `ParcelAudioPlayer` rule, field for field. `parcelInfoOfEvent` reads the caps
  ParcelProperties event — `ParcelData` for the parcel (local id, name, MusicURL,
  MediaURL, MediaID) and `MediaData` for the media's type and loop, "none/none"
  reading as no type, MediaData beating ParcelData for the type — and no
  ParcelData means no parcel, never an empty record. `parcelMediaOf` builds the
  `ParcelMedia` (blank URL with a zero id is no media; blank URL with a real id
  is a record carrying the id), `mediaType` the same "none/none" rule, and
  `parcelMediaOfUpdate` the ParcelMediaUpdate shape (blank URL + zero id
  unloads). `applyMediaCommand` is the flat command table: 0 STOP (resets the
  time, keeps the loop), 1 PAUSE, 2 PLAY, 3 LOOP (playing + loop), 6 TIME (a
  seek, clamped at zero), 8 UNLOAD (resets the state AND clears the media),
  13 LOOP_SET (flips the loop) — anything else leaves the state alone.
  `parcelMusicPlan(connected, settings, parcel, media, playback, userMediaPlay,
  lastSeekSeconds)` builds the two-stream plan: the music stream is the parcel's
  MusicURL, played while connected and music is on, looped, at `musicVolume`;
  the media is the parcel media when it is audio-only, played when the
  simulator commands PLAYING (user play is false this step — the later chunk),
  looped from the playback or the media; a seek fires once per distinct
  playback time over zero, in milliseconds, and the plan passes a URL only while
  the stream is wanted — unwanted is released, not held paused. A media URL
  change on ParcelProperties resets the playback (the flat rule). The seek clock
  advances whenever audio stands, even while music is off — the flat player's
  own bookkeeping, kept verbatim. `parcelMusicStatusLine(musicOn, musicUrl,
  status)` names the row's description: MUSIC OFF / NO STREAM / LOADING
  STREAM... / PLAYING / PAUSED / COULD NOT PLAY / PARCEL STREAM.
- The player (`quest/audio/StreamPlayer.kt`): the flat viewer's `StreamPlayer`
  ported field-for-field apart from its package, `app.linkpoint.viewer.audio` →
  `app.linkpoint.quest.audio`; source blob
  `0a8c274630d29f9253c270f7faf7ee39f62e05b3`, ported blob
  `221acae8fd47b9892a5f0ce487070040a22573f4`, pinned in docs/SEAM.md beside the
  sound-backend port, the harness asserting the ported SHA. `ParcelMusicPlayer`
  (`quest/audio/ParcelMusicPlayer.kt`, shell-owned) holds two of them — music at
  `musicVolume`, media at `previewVolume` — with `apply(ParcelMusicPlan)`,
  `stop()`, `release()`, and the volatile `musicStatus` / `musicMessage` /
  `mediaStatus` / `mediaMessage` the row reads. Main thread only: the activity
  applies the plan on the UI thread, never from a callback's scope.
- The settings (`quest/xr/VrAudioSettings.kt`): `withMusicOn` +
  `musicVolumeUp` / `musicVolumeDown` (a no-op while music is off, the flat
  slider's disabled rule, each step landing on a clean tenth) +
  `musicVolumeLevel` / `musicVolumePercent` (from the level, never the raw
  float) + `musicVolume()` — the music half of the step-183 model, now applied
  instead of carried.
- The view (`quest/xr/VrAudioSettingsPanel.kt`): the MUSIC row is live.
  `AudioSettingsItem.MUSIC` / `MUSIC_VOL_DOWN` / `MUSIC_VOL_UP`, the steppers at
  `PanelRect(0.6406f/0.7344f, 0.5351f, 0.0781f, 0.0781f)` inside the music row,
  `itemAt` checking the steppers before the music row (the step-183 discipline:
  a tap on a stepper steps, never toggles). `AudioSettingsPanelState` gains
  `musicStatus: String = ""` — empty renders as "PARCEL STREAM" — and
  `drawMusicRow` draws the box + teal X when on, the stream-state description,
  the steppers, and the percent at the right edge; `drawStepper` gains an
  `enabled` param, the volume call sites passing `soundOn`, the music call
  sites passing `musicOn`, so a dim stepper is a disabled stepper on both rows.
  The two step-183 checks that pinned the dim row were updated, not deleted:
  the row now names the stream state instead of NOT HERE YET, and the music
  row hits instead of missing.
- The feed (`quest/session/RegionConnect.kt`): three new constructor listeners
  after `onSoundEvent`, the same doc idiom — `onParcelProperties` (the
  `ParcelInfo` from the caps ParcelProperties event), `onParcelMedia` (the
  `ParcelMedia`, or null when the parcel carries none), `onMediaPlayback` (the
  `MediaPlayback` after a command) — and the parcel state beside
  `capabilities`: public `parcelInfo: ParcelInfo?`, `parcelMedia: ParcelMedia?`,
  `mediaPlayback: MediaPlayback` (private set). The `onSimEvent`
  "ParcelProperties" arm parses via `parcelInfoOfEvent`, resets the playback on
  a media URL change, and invokes all three listeners; the `onMessage` arms
  carry `Incoming.ParcelMediaUpdate` (no playback reset — an update is a
  refresh, not a new parcel) and `Incoming.ParcelMediaCommand` (UNLOAD clears
  the media too), through the already-vendored decodes (Low 420 / Low 419).
  `closeCircuit()` resets the parcel state, calling no listener there. One
  naming note, kept honest: the new listener is `onParcelProperties`, not
  `onParcelInfo` — RegionConnect already had an `onParcelInfo` for the
  `Incoming.ParcelInfoReply` listener, and the two cannot share the name.
- The activity wiring (`QuestVrActivity.kt`): the `parcelMusicPlayer` lazy
  factory + `parcelMusicLastSeekSeconds` (NaN at start) + `applyParcelMusic()`
  (UI thread only — a disconnected plan silences, `userMediaPlay = false`) +
  `stopParcelMusic()`; `applyAudioSettings()` now also calls
  `applyParcelMusic()`, its only call site being the UI-thread sound dispatch.
  The three parcel listeners in the RegionConnect construction each post
  `runOnUiThread { applyParcelMusic() }` — the callbacks fire on the event
  queue's / circuit's scope and the player is main-thread only. The sound
  dispatch gains the MUSIC arms (`withMusicOn`, `musicVolumeDown` / `Up`,
  the status "MUSIC ON/OFF" / "MUSIC <pct>", the refusal "MUSIC OFF" for the
  music steppers while music is off), and the sound pixels provider passes
  `musicStatus = parcelMusicStatusLine(audioSettings.musicOn,
  regionConnect?.parcelInfo?.musicUrl, parcelMusicPlayer?.musicStatus?.name ?:
  "IDLE")` — the player reports IDLE before any stream opens, so a streamless
  parcel reads NO STREAM, never a stale PLAYING. `stopParcelMusic()` sits
  beside all four `worldSoundScene?.stopAll()` sites (the Exit-VR thread, the
  fresh-login reset, `onRegionChanged`, `onTeleportArrived`), and `onDestroy`
  releases the player and nulls it — the parcel music never outlives the
  world sound it rides beside.

## What the wearer hears

- Standing in a parcel with a music stream, the stream plays while music is
  on — at the music volume, looped — and stops the moment music is turned off,
  the wearer leaves the parcel, or the connection drops: the URL is released,
  not held paused, so nothing stale resumes.
- A parcel's audio media starts, pauses, seeks and unloads on the simulator's
  command — the parcel owner's media player drives it, the wearer hears it —
  and a video or web media URL never plays through the speakers: the flat
  viewer opens that in another app, and this shell does the same by not
  playing it at all.
- The MUSIC row says what is happening: MUSIC OFF when the toggle is off, NO
  STREAM when the parcel carries none, LOADING STREAM... while the stream
  opens, PLAYING / PAUSED while it runs, COULD NOT PLAY when it fails — and
  the percent at the row's right edge, stepped a tenth at a time, dim while
  music is off.

## Honesty rules (all harness-checked)

- The parcel event carries the music URL and the media, type and loop out of
  MediaData — and no ParcelData is no parcel, never an empty record; without
  MediaData the media reads out of ParcelData, "none/none" reading as no type.
- Blank URL with a zero id is no media; blank URL with a real id is a record
  carrying the id; the media type "none/none" is no type, an audio type stands.
- The command table is the flat table: STOP resets the time and keeps the loop,
  PAUSE and PLAY keep the rest, LOOP sets playing + loop, TIME seeks clamped
  at zero, LOOP_SET flips the loop, UNLOAD resets the state and clears the
  media, an unknown command changes nothing.
- The plan: disconnected plans silence with the URLs released, not held;
  connected with music on plays the stream at the music volume while the media
  is offered but not playing; a PLAYING command plays the audio media and a
  video media never plays; music off releases both streams; a seek fires once
  per distinct time, never at zero, never twice.
- The status line names off, no stream, and each player state; the music
  steppers step a tenth and freeze while off, the percent reading from the
  level.
- The hit test: the music steppers hit before the music row, the row hits, the
  gaps and a non-finite UV miss; the render draws the music box X while on and
  none while off, the steppers teal while on and dim while off, the percent
  bright while on and never bright while off, and the stream state on the
  description line — "PARCEL STREAM" reaching past where "PLAYING" ends.
- The StreamPlayer port is blob-identical apart from its package — the harness
  asserts the ported SHA beside the sound-backend port's.

## What is NOT here

- User play for parcel media — LANDED Dec 9, 2026 as M6 step 186
  (docs/M6-MEDIA-PLAY.md): the MEDIA row on the sound view, the wearer's local
  play override (FOLLOW / PLAY / PAUSE) — the simulator's commands no longer
  decide alone.
- No video or web media through the speakers: a video-type media URL is
  offered nothing and plays nothing — the flat viewer opens it in another app.
- No SoundWAV in the world, the preview, or the parcel player either: the
  fetcher is Ogg-only by the flat viewer's own design, so a WAV the grid
  triggers fails the Ogg check and never plays — the WAV path is a flat-viewer
  gap, not a Quest one.
- No new wire: the feed rides the caps ParcelProperties event and the
  already-vendored ParcelMediaUpdate / ParcelMediaCommandMessage decodes — no
  new message, no trunk change, so no SEAM entry beyond the StreamPlayer port
  pin.
