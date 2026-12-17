# M6 step 462 — media time discontinuity, reported

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Step 461 reported the VIDEO decoder's
subtitle data and called the MediaPlayer
listener surfaces covered. A fresh survey
of the player's listener set found one
still absent: grep confirmed no
`setOnMediaTimeDiscontinuityListener`
anywhere in app/src or tools. When the
platform told the player its media clock
had jumped, the word went nowhere, and a
wearer watching a face had no word back
that a discontinuity had even been
reported. This listener is
content-bearing like steps 459–461's:
the call carries a `MediaTimestamp`, not
just a code. Taken honestly, the
timestamp itself is not read, stored or
shown — clock values on a status line
would be content this shell has never
carried (steps 448–461 never read codes,
percents, URLs, titles, dimensions, text,
metadata or subtitle data), and acting
on the jump (seeking or resyncing) would
be its own deliberate surface. Only the
fact that the player reported a
discontinuity is reported, once per
decoder; repeats stay silent rather than
restating the identical content-free
line over whatever stands there. Nothing
is decided new: playback is not paused,
seeked or stopped, and stands exactly as
before (steps 448–461 reasoning). The
DRM listeners
(`setOnDrmInfoListener` /
`setOnDrmPreparedListener`) and the
routing listener remain not taken: DRM
preparation is a behaviour this shell
has never started, and routing belongs
with an audio-output surface, not this
reporting pattern.
`onGeolocationPermissionsHidePrompt`
stays not taken (step 442).
HOME/reload, Asset Blacklist and
downloads staying unsupported remain
Joe's calls, unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure model beside step 461's:
  `MediaTimeDiscontinuity` (REPORTED
  only for the first discontinuity a
  decoder reports; repeats IGNORED;
  paused/objectMedia stated, changing
  nothing). There is no absent case:
  the timestamp is always delivered but
  is never read, so it does not enter
  the model. Status lines:
  `FACE n TIME DISCONTINUITY` /
  `PARCEL TIME DISCONTINUITY`; IGNORED
  formats as the empty string and is
  never shown. First-per-decoder is
  the steps 440–461 reasoning: the
  line carries nothing about the
  timestamp, and a repeat would
  restate it identically.
- `AndroidMediaDecoderSource` gains an
  `onTimeDiscontinuity` callback, a
  per-decoder
  `VideoStanding.timeDiscontinuityReported`
  flag, and
  `player.setOnMediaTimeDiscontinuityListener`
  beside the subtitle-data listener,
  before `prepareAsync`
  (SDK-verified via javap against
  android-37: `void
  onMediaTimeDiscontinuity(MediaPlayer,
  MediaTimestamp)` and `void
  setOnMediaTimeDiscontinuityListener(...)`;
  api-versions.xml puts both since
  API 28, below minSdk 29, so no
  gate owed). It reports
  first-per-decoder, current only; the
  timestamp is never read
  (all lambda parameters unnamed), so
  nothing is retained, shown or
  logged, and the decoder is NOT
  stopped either: a clock jump is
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
- `QuestVrActivity` wires
  `onTimeDiscontinuity`
  panel-else-touch exactly like
  `onSubtitleData`: the controls
  panel when it shows this object (not
  error-styled), else the touch status
  line. Moves nothing, sim never told.
- Harness section 516
  (`tools/ProbeHarnessMediaTimeDiscontinuity.kt`),
  13 checks; the fixed verify.sh list
  gained the file (contents edited
  only, invocation unchanged).

## Still owed

First run on a Quest: whether
MediaPlayer sends media-time
discontinuities for media faces, and at
what cadence, is a device-run fact.
Nothing here acts on the jump — it is
reported once per decoder and playback
stands as it did; seeking or resyncing
on it would be a separate deliberate
decision. HOME/reload, Asset Blacklist
and downloads remain Joe's calls.

## Landing

Step landed Dec 17, 2026: remote
69c12c6927cbfb3bd33bb446f96a1970ca9596bd,
tree 4070a4f73f73c667dfa9b198a252384d6b6546d1
verified local = remote, sync gate OK,
standing 422 on ref-create, patch_ref
200, head re-read separately. Verify:
the run passed the harness (6141
total, section 516's 13 checks
included) and the Android compile
stage, then the native stage stopped
exit 127 — the NDK r27c tree is gone
from this VM (disk cleanup; no
download taken, source-only). This
step touches no native code, so the
stages covering it passed; the native
check is owed once an NDK stands
again. UNVERIFIED-ON-DEVICE.
