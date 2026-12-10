# M6 step 183 — sound settings from VR

Dec 9, 2026 (remote 578988184ed4002b9de9c9f255a4ede9164a5832). The scene ran enabled at full
volume and the preview played flat at full volume — the shell carried no soundOn /
soundVolume, so the wearer could not mute the world, could not turn a loud waterfall down,
could not stop a preview from ever starting. A viewer with no volume is a television with
no knob: the flat viewer has had its Sound screen (on/off + volume + music) since the
beginning, and the Quest shell had nothing. This step carries the flat viewer's
AudioSettings into VR — its defaults, its key names, its SoundController rule — and puts
the controls on the login panel, where the shell's other device settings (the capture
toggles) already live.
Still UNVERIFIED-ON-DEVICE: first run on a Quest.

## What landed

- The model (`quest/xr/VrAudioSettings.kt`):
  `VrAudioSettings(soundOn, soundVolume, musicOn, musicVolume)` — the flat viewer's
  `AudioSettings` shape, carried into VR: the flat defaults ride unchanged (sound on at
  0.8, music on at 0.6) and the flat Prefs keys ride verbatim (`sound_on` / `sound_volume`
  / `music_on` / `music_volume`), so the store is the flat viewer's shape per key.
  `VOLUME_STEP` (0.1 — the panel has no slider, so the wearer steps the volume a tap) +
  `VOLUME_LEVELS` (10 — the level bar's blocks) + `volumeUp` / `volumeDown` (a no-op
  while sound is off, the flat slider's disabled rule, and each step lands on a clean
  tenth, so 0.8 + 0.1 reads 0.9, never 0.90000004) + `volumeLevel` / `volumePercent`
  (from the level, never the raw float — "80%", not 0.8f dust) + `previewVolume` (0
  while sound is off, the stored volume otherwise) + `applyToScene` (the flat viewer's
  SoundController rule: `scene.enabled = soundOn; scene.masterVolume = soundVolume`) +
  `fromPrefs` (each key read with its own type, a missing or wrong-typed value reading
  as the flat default, the volume clamped 0..1 — a stored value outside the range never
  reaches the scene). Music is applied now: LANDED Dec 9, 2026 as M6 step 185
  (docs/M6-PARCEL-MUSIC.md) — the parcel music player plays the parcel's MusicURL
  stream while connected and music is on, and the audio-only parcel media on the
  simulator's command, music at musicVolume, media at previewVolume.
- The view (`quest/xr/VrAudioSettingsPanel.kt`): the capture view's shape — the same
  panel geometry, the same rows, the same laser + trigger-click pointer. Three rows:
  SOUND (the on/off toggle — the capture row's box + X, the state at the right edge),
  VOLUME (the level bar + VOL- / VOL+ steppers + the percent — the flat slider's drag
  replaced by step buttons, the panel has no slider), MUSIC (live since step 185 — the
  toggle box + the stream-state description + the music steppers + the percent, the
  steppers hit before the row). The volume steppers dim while sound is off —
  the flat slider's disabled rule, visible — and a tap on them then is silence, never a
  step. DONE returns to the form. The layout is the single source of truth for the
  pixels and the hit test, the form's discipline: the steppers are checked before the
  volume row they sit inside, so a tap on VOL- steps down and never toggles sound, and
  the music steppers are checked before the music row they sit inside, so a tap on a
  music stepper steps the music volume and never toggles music, and the level bar, the
  title and a non-finite UV are never a hit.
- The form button (`quest/xr/LoginFormPixels.kt`): `LoginFormField.SOUND` + the SOUND
  button on the login form's title row, top-left right of ACCOUNTS (the same size,
  clear of the centred LINKPOINT title) — the capture-toggles precedent for device
  settings. The chat, inventory, radar, profile and teleport views are all full, and
  the inventory title is centred and can run full width, so no button is safe there.
  The exhaustive click `when` gains its SOUND arm; the keyboard snapshot's value /
  cursor arms need none (SOUND opens the sound view, never the keyboard).
- The activity wiring (`QuestVrActivity.kt`): the `AUDIO_PREFS`
  (`linkpoint_quest_audio`) store with `loadAudioSettings` / `saveAudioSettings`
  (write-through on every change, loaded at startup beside the capture toggles) +
  `applyAudioSettings` (the scene takes enabled + masterVolume, and turning sound off
  stops the playing preview at once — its channel is the backend's, not the scene's,
  so the preview is stopped explicitly — and stops the scene at once; a preview still
  loading when sound turns off is cancelled too, so its bytes never start at volume 0
  while sound is off) + the `worldSoundScene()` factory applying the settings at
  creation (a scene never starts at full volume when the wearer asked for off or 0.5)
  + the preview fetch tick playing flat at `previewVolume()` + `playSound` refusing a
  tap while sound is off at once ("SOUND OFF" on the inventory status line, the NO
  ASSET ID / NOT CONNECTED idiom) + the pixels provider's `soundOpen` branch with its
  pixel cache, the click dispatch's `soundOpen` branch, and the view closing on Exit
  VR, on a fresh panel, and on a fresh login (the settings stand — they are stored, not
  panel state).

## What the wearer hears

- The SOUND button on the login form opens the sound view before login: SOUND ON/OFF
  and the volume in 0.1 steps, the level bar and the percent showing the level — and
  the choice stands across logins, because it is the wearer's device preference, not
  one session's.
- Turning sound off silences the world at once — the waterfall stops mid-loop, not at
  the next tick — and stops a preview at once; turning it back on restores the volume
  the wearer had, the toggle never touches the level.
- A preview tap plays flat at the wearer's volume, and a tap with sound off is refused
  at once ("SOUND OFF"), never a silent play that looks broken.
- The world scene plays at the wearer's volume from its first sound: a scene created
  after the wearer chose 0.5 never starts at full volume.

## Honesty rules (all harness-checked)

- The defaults are the flat defaults (sound on at 0.8, music on at 0.6) and the keys
  are the flat keys — a Quest wearer and a flat wearer start at the same volume, and
  the store is the flat viewer's shape per key.
- A step while sound is off is a no-op, and the steppers draw dim while off — the flat
  slider's disabled rule, visible, so the wearer is never left wondering why the bar
  did not move.
- Each step lands on a clean tenth: 0.8 + 0.1 is 0.9, and the percent reads from the
  level ("80%"), so float dust never shows as a ninth block at 90% or a wrong percent.
- The scene takes enabled + masterVolume from the settings, and the behaviour is
  checked on a real SoundScene with a fake backend: off means an attached loop never
  plays, 0.5 means a gain-0.5 loop plays at 0.25 — the gain times the master, the
  SoundScene rule.
- Music rides the model and the store at the flat defaults, and the view says NOT HERE
  YET — never a toggle that changes nothing audible.
- The SOUND button sits clear of the title and of ACCOUNTS, and the form's layout
  check still holds: every field rect inside the panel, none overlapping.
- The sound view's rows, music row, steppers and DONE hit, and the level bar, the
  title and a non-finite UV miss — the drawn view and the clickable view are the one
  layout, so they can never drift.

## What is NOT here

- In-world sound control — LANDED Dec 9, 2026 as M6 step 184
  (docs/M6-AUDIO-IN-WORLD.md): the SOUND view no longer lives only on the login
  panel — the radar view's title row now carries a SOUND button opening the same
  `VrAudioSettingsPanel`, DONE returning to the radar.
- Parcel music player — LANDED Dec 9, 2026 as M6 step 185
  (docs/M6-PARCEL-MUSIC.md): the MUSIC row is live, the parcel's MusicURL stream plays
  while connected and music is on, the audio-only parcel media plays on the simulator's
  command.
- User play for parcel media — LANDED Dec 9, 2026 as M6 step 186
  (docs/M6-MEDIA-PLAY.md): the MEDIA row on the sound view, the wearer's local
  play override for the parcel media (FOLLOW / PLAY / PAUSE).
- No SoundWAV in the world or the preview either: the fetcher is Ogg-only by the flat
  viewer's own design, so a WAV the grid triggers fails the Ogg check and never plays
  — the WAV path is a flat-viewer gap, not a Quest one.
- No new wire: the settings are device-local (SharedPreferences, the capture toggles'
  shape) — nothing about them crosses the circuit, so no SEAM entry is owed.
