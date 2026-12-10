# M6 step 184 — in-world sound control from VR

Dec 9, 2026 (remote 22db9d80f68b11a7cc5501949284f101505190f8). The sound settings view
landed on the login panel in step 183 — and stayed there. Once the wearer was in-world
there was no way to mute the waterfall, no way to turn a loud loop down, no way back to
the knob without logging out: the login panel is behind the wearer the moment they
enter the world. A viewer whose volume control only exists before login is a television
whose knob falls off when you sit down. The chat view is full, so the in-world SOUND
view could not live there — but the radar view is the family's overflow host for
in-world views (the objects list's step-141 precedent), and its title row has the free
seat. This step puts a SOUND button on the radar view's title row, opening the same
`VrAudioSettingsPanel` the login form opens — one view, one store, reached from either
side of login.
Still UNVERIFIED-ON-DEVICE: first run on a Quest.

## What landed

- The button (`quest/xr/VrRadar.kt`): `RadarPanelHit.Sound` + `RadarPanelLayout.soundButton`
  = `PanelRect(0.0469f, 0.0312f, 0.1875f, 0.0625f)` — the teleport PLACES button's
  geometry (192×32 px at 1024×512), top-left in the title row — + `rect()` / `itemAt()`
  arming it, the layout's discipline: the button sits inside the panel, clear of the
  title, the plot, the list and the buttons. `RadarPanelState.soundOn: Boolean = true`
  rides the state, and the rasterizer draws the SOUND button teal with its line-type
  label and the hover outline — dim `BUTTON_FILL_BUSY` while sound is off, the BALANCE
  idiom: the button itself says whether the world is audible.
- The activity wiring (`QuestVrActivity.kt`): the radar dispatch's `RadarPanelHit.Sound`
  arm (`soundOpen = true`, the status cleared) + the radar dispatch guard now reading
  `if (radarOpen && keyboardField == null && !soundOpen)` — a tap on SOUND opens the
  view instead of falling through to the radar — + `closeRadarPanel()` now closing the
  sound view beside the radar, and the `onChatToggle()` else-branch closing the sound
  view beside `radarOpen = false` (otherwise the sound pixels would sit over the chat
  view while the chat branch took the clicks) + the radar pixels-provider branch
  passing `soundOn = audioSettings.soundOn`, so the button dims from the same stored
  setting the scene obeys. The pixels provider already checked `soundOpen` before
  `radarOpen`, and the dispatch order (objects → radar → transactions → chat →
  capture → sound → accounts → form) already put sound after radar — the new arm slots
  into the order that was already there. Sound-over-radar is mutually exclusive with
  the objects view, each branch returning first or guarded, so no two views can claim
  the panel. `closeChatPanel()` needs no change: its callers cannot run while
  sound-over-radar is open, and the Exit-VR teardown and fresh-login sites already
  close `soundOpen` explicitly.
- The view is the step-183 view, unchanged: the same `VrAudioSettingsPanel` (SOUND
  toggle, VOLUME steppers, the MUSIC row live since step 185, DONE), the same `AUDIO_PREFS` store, the same
  `applyAudioSettings` — DONE returns to the radar, and the setting stands across
  logins because it is the wearer's device preference, not one session's.

## What the wearer hears

- The SOUND button on the radar's title row opens the sound view from inside the
  world: SOUND ON/OFF and the volume in 0.1 steps, the level bar and the percent — and
  DONE returns to the radar, the list and the plot exactly where they were.
- The button dims while sound is off, so the wearer can see the world is muted without
  opening the view — and a tap on it still opens the view, so muting is never a dead
  end.
- Turning sound off from the radar silences the world at once, the same as from the
  login panel — the waterfall stops mid-loop, the preview stops at once — because both
  buttons drive the one stored setting and the one `applyAudioSettings`.

## Honesty rules (all harness-checked)

- The SOUND button sits inside the panel, clear of the title, the plot, the list and
  the buttons — the layout check still holds: every rect inside the panel, none
  overlapping, the title's left edge (0.4414) well clear of the button's right edge
  (0.2344).
- The button hits at its centre, and the title, the plot, the list gaps and a
  non-finite UV miss — the drawn button and the clickable button are the one layout,
  so they can never drift.
- The button draws teal with its label while sound is on, dim while sound is off, lit
  on hover — and no title white ever lands inside the button rect, so the label is
  the button's own.
- The state defaults `soundOn` true — the flat default, the same as the login panel's
  view, so the two buttons never disagree about what the wearer hears.
- The sound view reached from the radar is the step-183 view: the same rows, the same
  steppers, the same DONE — one view, not a second copy that could drift.

## What is NOT here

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
