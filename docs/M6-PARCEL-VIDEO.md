# M6 step 412 — parcel video caller

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 404–411 resolved object media whole and
landed the decoder source (WebView WEB +
MediaPlayer/ImageReader VIDEO), but parcel media
that was not audio-only still read
`VIDEO - NOT PLAYED`: the parcel music player
(step 185) sounds audio, and nothing fed the
decoder the parcel's video/page. The vendored
model pins the replacement surface —
`ParcelMedia.mediaId` is "the texture the media
replaces on objects that use it" — and nothing
else in the vendored trunk/base code or docs
pins parcel-media texture replacement further:
no flat/trunk caller plays parcel video, so the
choices below that the vendored code does not
pin are recorded as this shell's, not presented
as the official viewer's.

## What landed

- `quest/xr/VrParcelMusic.kt`: `parcelVideoMedia`
  (the one candidate rule — non-audio, URL, real
  media id, size within the viewer's 2048
  ceiling rejected-not-clamped; audio stays the
  music player's, no double-play),
  `parcelMediaPlugin` (declared type first —
  video/* VIDEO, text/html WEB, the
  mime_types.xml mapping; blank type resolves by
  scheme, http/https UNKNOWN for the HEAD probe;
  a declared type with no plugin stays UNKNOWN,
  never guessed), `parcelMediaWanted`, and
  `ParcelVideoState` for the row. The MEDIA row
  now answers video/page media: PLAY/PAUSE at
  the right edge, `LOADING VIDEO...` while wanted
  with no frame (never PLAYING on the tap),
  `PLAYING` only once a frame has landed,
  `PAUSED` / `STOPPED` / `COULD NOT PLAY`, and
  `VIDEO - NOT PLAYED` only when nothing can
  play it here (no screen id, no URL, oversize).
- `quest/session/ParcelMediaVideo.kt` (pure):
  the parcel media stands as one impl in the
  session registry under a synthetic key
  (`PARCEL_MEDIA_KEY`, face index -1), its
  `mediaTextureId` the parcel media id itself —
  so the step-409 decoder manager (cap, bounded
  retry), step-405 HEAD probe, frame seam, and
  failure retirement serve it unchanged.
  `stepParcelMediaImpl` maps simulator state +
  wearer control to LOADING / PLAYING / PAUSED /
  STOPPED (pause-before-first-frame rides the
  vendored `previousState`, decoder starts
  paused, first frame lands PAUSED); a failed
  impl stands until the media moves or the
  wearer presses PLAY. `parcelMediaFaces` scans
  faces whose TextureEntry texture is the media
  id (explicit faces, plus the whole face range
  for a default texture).
- `ViewerSession.applyParcelMedia`: the activity
  feeds parcel media + simulator playback +
  wearer control + music settings on every
  parcel apply (the feed the music plan reads).
  Snapshot merges the parcel impl, switched
  faces join `mediaPlayingFaces` only once a
  frame has landed (PLAYING, or PAUSED with the
  texture created — pause keeps the last frame;
  the object-media plan now reads the same rule),
  frames upload under the media id, volume is
  the music volume, a simulator TIME seek reaches
  a live decoder at once or rides the Start, and
  clearWorld/disconnect drop the feed (decoders
  stop, faces revert). The decoder manager
  restarts a decoder whose loop moved (the
  source has no set-loop verb), so parcel
  LOOP_SET is honoured.
- Render: the snapshot/create carry
  `parcelMediaTextureId` while switched; the
  resolver and prim texture feed treat a parcel
  face resident-only under that id (never an
  asset fetch while switched; before the first
  frame the face keeps its TextureEntry texture,
  the placeholder the media id names). The sync
  signature folds the id so a media move
  rebuilds.
- Activity: parcel apply feeds the session,
  stop clears it, the MEDIA tap toggles video
  like audio and reports the row's own words.

## Unpinned choices, recorded

- The music toggle gates parcel media whole
  (the audio plan's rule): music off stops the
  parcel decoder, picture included, and volume
  is the music volume. Whether the official
  viewer separates parcel video from the music
  toggle/volume is not pinned in vendored code.
- A declared parcel type is trusted without a
  HEAD probe; only a blank type probes. Whether
  the official viewer probes parcel media whose
  type is declared is not pinned.
- Replacement reads the TextureEntry texture
  only; material BASE_COLOR slots naming the
  media id are not replaced (not pinned).
- Simulator PAUSED with no frame yet loads the
  decoder start-paused so the paused frame
  shows; STOPPED reverts faces to the
  placeholder. Parcel auto-play settings
  (`ParcelMediaAutoPlayEnable`) do not gate the
  simulator's own PLAY command here — the
  command is the grid's instruction, the wearer's
  PAUSE is the local override.
- Parcel video counts against the decoder cap
  (4) with no priority boost; over cap it stays
  LOADING, counted, never faked.
- `autoScale` is carried on the model and not
  read, like object media: decoder size is the
  resolved texture size.

Known gaps: no click/keyboard into a parcel
page (focused-face delivery is object-media
only), frame V orientation remains the standing
device check, and a parcel page's audio volume
has no WebView verb (step 410's recorded gap).

Harness section 466
(`tools/ProbeHarnessParcelVideo.kt`), 14 checks:
candidate/plugin/row rules, impl step, face
scan, session Start/no-switch-before-frame,
frame switch + upload id, pause/resume/stop,
audio never decodes, WEB + HEAD-probe plugin,
seek/volume/loop, bounded failure + PLAY
restart, music-off/clear stop, render
resolution/signature, activity pins. No check
claims a decoder ran.

## Next

First Quest run (offscreen WebView draw + touch
dispatch, ImageReader format, V orientation,
parcel video on a real screen prim) — or the
next M6 parity piece: drag/scroll into a focused
page, parcel-page click delivery. Asset
Blacklist only if Joe wants.

## Landing

Step landed Dec 16, 2026: remote
244e3ecf993e498d4309b752e098c877061816f0, tree
f871afa3ec9304d196494633dcfa3c9a3d8c1cb6 verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: run 1 harness compile failed on a nested
comment opener in a KDoc (fixed), run 2 section
466 all PASS with one pre-existing check pinning
the old paused-face behaviour (updated to the
landed-frame rule), run 3 exit 0, "M2 verify OK",
5551 total. UNVERIFIED-ON-DEVICE.
