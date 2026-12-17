# M6 step 458 — media video size, reported

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Steps 456/457 reported the VIDEO
decoder's player info calls and
buffering updates and left the
video-size listener as a separate
content-bearing decision. Grep
confirmed no
`setOnVideoSizeChangedListener`
anywhere in app/src or tools: when
the platform told the player the
video's size, the word went nowhere,
and a wearer watching a face had no
word back that a size had even been
reported. This listener is
content-bearing like step 457's: the
call carries measurements, the video
width and height, not just a code.
Taken honestly, the measurements
themselves are not read, stored or
shown — dimensions on a status line
would be content this shell has
never carried (steps 448–457 never
read codes, percents, URLs or
titles), and the face already shows
the picture at its own size. Only
the fact that the player reported a
video size is reported, once per
decoder; repeats the platform may
send as the size settles or changes
stay silent rather than restating
the identical content-free line over
whatever stands there. Nothing is
decided new: playback is not
paused, seeked, resized or stopped,
and stands exactly as before (steps
448–457 reasoning).
`onGeolocationPermissionsHidePrompt`
stays not taken (step 442).
HOME/reload, Asset Blacklist and
downloads staying unsupported remain
Joe's calls, unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure model beside step 457's:
  `MediaVideoSize` (REPORTED only for
  the first video size a decoder
  reports; repeats IGNORED;
  paused/objectMedia stated, changing
  nothing). There is no absent case:
  the width and height are always
  present but are never read, so they
  do not enter the model. Status
  lines: `FACE n VIDEO SIZE` /
  `PARCEL VIDEO SIZE`; IGNORED
  formats as the empty string and is
  never shown. First-per-decoder is
  the steps 440–457 reasoning: the
  line carries nothing about the
  size, and a repeat would restate it
  identically.
- `AndroidMediaDecoderSource` gains an
  `onVideoSize` callback, a
  per-decoder
  `VideoStanding.videoSizeReported`
  flag, and
  `player.setOnVideoSizeChangedListener`
  beside the buffering and info
  listeners, before `prepareAsync`
  (SDK-verified via javap against
  android-37: `void
  onVideoSizeChanged(MediaPlayer, int,
  int)` and `void
  setOnVideoSizeChangedListener(...)`;
  no gate owed). It reports
  first-per-decoder, current only; the
  width and height are never read
  (all lambda parameters unnamed), so
  nothing is retained, shown or
  logged, and the decoder is NOT
  stopped either: a video size is
  information, not a refusal, and the
  error listener remains transport
  death. The reported flag lives on
  the per-decoder `VideoStanding`, so
  a replaced decoder starts fresh and
  its first call reports, while repeats
  on the same decoder stay silent.
  There is no transport analogue: the
  new-window transport is a WebView,
  not a player, so nothing there is
  ignored or reported.
- `QuestVrActivity` wires `onVideoSize`
  panel-else-touch exactly like
  `onBuffering`: the controls
  panel when it shows this object (not
  error-styled), else the touch status
  line. Moves nothing, sim never told.
- Harness section 512
  (`tools/ProbeHarnessMediaVideoSize.kt`),
  13 checks; the fixed verify.sh list
  gained the file (contents edited
  only).

## Not claimed

No player ran; whether Horizon OS's
MediaPlayer sends video-size changes
for media faces, and at what cadence,
is a device-run fact. Nothing here
acts on a size — it is reported
once per decoder and playback stands
as it did; reading the dimensions to
show or act on them would be a
separate deliberate decision.
HOME/reload, Asset Blacklist and
downloads remain Joe's calls.
