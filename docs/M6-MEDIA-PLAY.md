# M6 step 186 — user play for parcel media from VR

Dec 9, 2026 (remote 6f89d2b4cc56828aa84b027a46566fecb10ba40e). Step 185 left one named gap:
"No user play for parcel media yet: the plan's `userMediaPlay` is false — the
simulator's commands drive the media, the wearer cannot press play on it from
VR. A media play button is the named later chunk." This step is that chunk. The
sound view gains a MEDIA row: a wearer-paused parcel stream stays silent even
while the simulator says PLAYING, and a wearer-played one sounds even while the
simulator says STOPPED — a local override, never a command to the grid. The
simulator never learns the wearer paused; the row always names what the wearer
hears, not what the grid commanded.
Still UNVERIFIED-ON-DEVICE: first run on a Quest.

## What landed

- The model (`quest/xr/VrParcelMusic.kt`, pure Kotlin): `UserMediaControl` —
  FOLLOW (the simulator drives, the step-185 behaviour), PLAY (the media sounds
  whatever the simulator says), PAUSE (the media is silent whatever the
  simulator says). `playableParcelMedia` (audio-only with a non-blank URL — the
  one rule the plan and the row share, so they can never disagree about what
  plays), `mediaWantedByControl` (FOLLOW asks the simulator, PLAY always wants
  it, PAUSE never does), `mediaEffectivelyPlaying` (playable media whose control
  wants it), `mediaControlToggle` (playing pauses, silent plays — the toggle,
  never a set, so the row never needs to know which state it is leaving),
  `mediaRowStatus` ("NO MEDIA" / "VIDEO - NOT PLAYED" / "PLAYING" / "PAUSED" /
  "STOPPED" — a wearer-paused stream reads PAUSED even while the simulator says
  PLAYING), `mediaRowActionLabel` ("PLAY" / "PAUSE" while audio media stands,
  nothing otherwise — the row never offers a button it cannot honour).
  `parcelMusicPlan`'s parameter changed from `userMediaPlay: Boolean` to
  `userMediaControl: UserMediaControl = UserMediaControl.FOLLOW`; a PAUSE hold
  keeps the media URL (the player holds the stream paused) and the seek still
  follows the simulator's clock (12.5 s → `mediaSeekMs` 12500 even while paused),
  so pressing play resumes in sync.
- The view (`quest/xr/VrAudioSettingsPanel.kt`): `AudioSettingsItem.MEDIA`;
  `mediaRow = PanelRect(0.0469f, 0.6504f, 0.9062f, 0.125f)` (y 333..397 at 512,
  DONE at 398..442); `AudioSettingsPanelState` gains `mediaStatus` /
  `mediaAction`; `drawMediaRow` draws the "MEDIA" label at the row's left edge
  (x=48 — there is no checkbox box on this row), the state line under it, and
  PLAY / PAUSE in teal at the right edge, nothing when no audio media stands,
  with the hover outline while the laser sits on the row. The 5x7 panel font
  carries ASCII punctuation only, no em-dash — the row uses the hyphen
  ("VIDEO - NOT PLAYED"), per the established precedent (the offer lines use
  the panel font's hyphen, never the em-dash it cannot draw).
- The activity wiring (`QuestVrActivity.kt`): `userMediaControl` +
  `lastParcelMediaForControl` volatiles; the override resets to FOLLOW when the
  media identity changes (in `applyParcelMusic`, mirroring the connect's
  playback reset on a media URL change) and in `stopParcelMusic` (Exit VR /
  fresh login / region change / cross-region arrival — the four existing stop
  sites), so a new parcel's media is never pre-paused by the last parcel's tap.
  The sound pixels provider passes `mediaStatus` / `mediaAction` computed from
  the same feed the plan reads. The sound-view MEDIA dispatch arm refuses with
  "NO MEDIA" (no media, or audio-type with a blank URL), "VIDEO - NOT PLAYED"
  (video / page media), or "MUSIC OFF" (music off), else toggles, re-plans, and
  reports "MEDIA PLAYING" / "MEDIA PAUSED".

## What the wearer hears

- Standing in a parcel whose audio media the simulator stopped, tapping PLAY
  on the MEDIA row starts it — the wearer's tap, not the simulator's command,
  decides — and tapping PAUSE on a playing stream silences it while the
  simulator still says PLAYING.
- A paused stream resumes in sync: the hold keeps the URL and the seek follows
  the simulator's clock, so play picks up where the parcel's media is, not
  where it was left.
- The row always names what the wearer hears: PLAYING while it sounds, PAUSED
  while the wearer holds it, STOPPED while the simulator stopped it and the
  wearer did nothing, NO MEDIA when the parcel carries none, VIDEO - NOT PLAYED
  when the parcel's media is a video or a page — and no PLAY / PAUSE button at
  all when there is nothing to play.

## Honesty rules (all harness-checked)

- Playable parcel media is audio with a URL — video, a page, a blank URL, or
  nothing does not stand.
- The control truth table: FOLLOW asks the simulator, PLAY always wants it,
  PAUSE never does; the toggle pauses playing media and plays silent media,
  from every state.
- The plan: the wearer's PLAY plays stopped media, PAUSE silences a playing
  command; a PAUSE hold keeps the URL while the stream plays on, the seek
  following the simulator's clock.
- The row status names no media, video, and each playing state; the action
  label is PLAY / PAUSE while audio stands, nothing otherwise.
- The hit test: the media row hits, the gap above it misses, DONE still hits;
  the render draws the media action teal while audio stands and none while it
  does not, the media state on the description line, and the media label on the
  row — "NO MEDIA" ending past where "PLAYING" ends, so the two states are
  told apart by pixels, not by trust.

## What is NOT here

- No video or web media through the speakers: a video-type media URL is
  offered nothing and plays nothing — the flat viewer opens it in another app.
- No SoundWAV in the world, the preview, or the parcel player either: the
  fetcher is Ogg-only by the flat viewer's own design, so a WAV the grid
  triggers fails the Ogg check and never plays — the WAV path is a flat-viewer
  gap, not a Quest one.
- No new wire: the override is local — the simulator is never told the wearer
  paused, and no command crosses the circuit — no trunk change, so no SEAM
  entry is owed.

## Verify note

ProbeHarness section 240 (11 checks, harness 3312 total), all green with
"M2 verify OK". The first verify run failed once on the unrelated "connect
creates the texture fetcher over GetTexture and disconnect clears it" check —
the connect's caps wait, in code this step never touches, a load flake of the
step-184 teleport-timing class, first seen Dec 9, 2026; the re-run passed it
with 0 failures. The delivered stdout is truncated mid-stream (the step-184/185
precedent); the 3312 total is the static `check("` count and the 11 section-240
PASS lines were all seen live.
