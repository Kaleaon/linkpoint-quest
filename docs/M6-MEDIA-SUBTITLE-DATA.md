# M6 step 461 — media subtitle data, reported

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Step 460 reported the VIDEO decoder's
timed metadata and left the subtitle-data
listener as the remaining MediaPlayer
surface. Grep confirmed no
`setOnSubtitleDataListener` anywhere in
app/src or tools: when the platform
told the player subtitle data was
available, the word went nowhere, and a
wearer watching a face had no word back
that subtitle data had even been
reported. This listener is
content-bearing like step 460's: the
call carries content, the subtitle data
itself, not just a code. Taken
honestly, the data itself is not read,
stored or shown — subtitle bytes on a
status line would be content this shell
has never carried (steps 448–460 never
read codes, percents, URLs, titles,
dimensions, text or metadata), and
showing subtitles properly would be its
own deliberate surface. Only the fact
that the player reported subtitle data
is reported, once per decoder; repeats
the platform may send as subtitles
advance stay silent rather than
restating the identical content-free
line over whatever stands there.
Nothing is decided new: playback is
not paused, seeked or stopped, no
track is selected or deselected, and
stands exactly as before (steps
448–460 reasoning).
`onGeolocationPermissionsHidePrompt`
stays not taken (step 442).
HOME/reload, Asset Blacklist and
downloads staying unsupported remain
Joe's calls, unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure model beside step 460's:
  `MediaSubtitleData` (REPORTED only for
  the first subtitle data a decoder
  reports; repeats IGNORED;
  paused/objectMedia stated, changing
  nothing). There is no absent case:
  the subtitle data is always delivered
  but is never read, so it does not
  enter the model. Status lines:
  `FACE n SUBTITLE DATA` /
  `PARCEL SUBTITLE DATA`; IGNORED
  formats as the empty string and is
  never shown. First-per-decoder is
  the steps 440–460 reasoning: the
  line carries nothing about the
  data, and a repeat would restate it
  identically.
- `AndroidMediaDecoderSource` gains an
  `onSubtitleData` callback, a
  per-decoder
  `VideoStanding.subtitleDataReported`
  flag, and
  `player.setOnSubtitleDataListener`
  beside the timed-metadata listener,
  before `prepareAsync`
  (SDK-verified via javap against
  android-37: `void
  onSubtitleData(MediaPlayer,
  SubtitleData)` and `void
  setOnSubtitleDataListener(...)`;
  api-versions.xml puts both since
  API 28, below minSdk 29, so no
  gate owed). It reports
  first-per-decoder, current only; the
  subtitle data is never read
  (all lambda parameters unnamed), so
  nothing is retained, shown or
  logged, and the decoder is NOT
  stopped either: subtitle data is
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
- `QuestVrActivity` wires `onSubtitleData`
  panel-else-touch exactly like
  `onTimedMetadata`: the controls
  panel when it shows this object (not
  error-styled), else the touch status
  line. Moves nothing, sim never told.
- Harness section 515
  (`tools/ProbeHarnessMediaSubtitleData.kt`),
  13 checks; the fixed verify.sh list
  gained the file (contents edited
  only, invocation unchanged). The
  buffering / video-size / timed-text
  harnesses' "carries no media
  content" checks now look for a
  standalone " title": their body
  slices run to the completion
  listener and now include this
  listener, and "subtitle" contains
  "title" — a false positive, not
  content carried.

## Still owed

First run on a Quest: whether
MediaPlayer sends subtitle data for
media faces, and at what cadence, is a
device-run fact. Nothing here acts on
the data — it is reported once per
decoder and playback stands as it did;
reading the data to show subtitles
would be a separate deliberate
decision. HOME/reload, Asset Blacklist
and downloads remain Joe's calls.

## Landing

Step landed Dec 17, 2026: remote
7e3f07d8a46593afb40c5644ab277e2c4b7d51a0,
tree 85749f2be9855fa4b878e63b964a3b2bdf983f9c
verified local = remote, sync gate OK,
standing 422 on ref-create, patch_ref
200, head re-read separately. Verify:
the first run failed four "carries no
media content" checks (buffering /
video-size / timed-text / subtitle-data)
on the "subtitle" contains "title"
false positive above; after that fix,
the re-run passed the harness (6128
total, section 515's 13 checks
included) and the Android compile
stage, then the native stage stopped
exit 127 — the NDK r27c tree is gone
from this VM (disk cleanup; no
download taken, source-only). This
step touches no native code, so the
stages covering it passed; the native
check is owed once an NDK stands
again. UNVERIFIED-ON-DEVICE.
