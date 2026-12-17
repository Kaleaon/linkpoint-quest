# M6 step 460 — media timed metadata, reported

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Step 459 reported the VIDEO decoder's
timed text and left the timed-metadata
listener as a separate content-bearing
decision. Grep confirmed no
`setOnTimedMetaDataAvailableListener` anywhere in
app/src or tools: when the platform
told the player timed metadata was
available, the word went nowhere, and a
wearer watching a face had no word back
that timed metadata had even been
reported. This listener is
content-bearing like step 458's: the
call carries content, the timed metadata
itself, not just a code. Taken
honestly, the metadata itself is not read,
stored or shown — metadata bytes on a
status line would be content this shell
has never carried (steps 448–459 never
read codes, percents, URLs, titles,
dimensions or text), and showing metadata
properly would be its own deliberate
surface. Only the fact that the player
reported timed metadata is reported, once
per decoder; repeats the platform may
send as metadata advances stay silent
rather than restating the identical
content-free line over whatever stands
there. Nothing is decided new:
playback is not paused, seeked or
stopped, no track is selected or
deselected, and stands exactly as
before (steps 448–459 reasoning).
`onGeolocationPermissionsHidePrompt`
stays not taken (step 442).
HOME/reload, Asset Blacklist and
downloads staying unsupported remain
Joe's calls, unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure model beside step 459's:
  `MediaTimedMetadata` (REPORTED only for
  the first timed metadata a decoder
  reports; repeats IGNORED;
  paused/objectMedia stated, changing
  nothing). There is no absent case:
  the timed metadata is always delivered
  but is never read, so it does not
  enter the model. Status lines:
  `FACE n TIMED METADATA` /
  `PARCEL TIMED METADATA`; IGNORED
  formats as the empty string and is
  never shown. First-per-decoder is
  the steps 440–459 reasoning: the
  line carries nothing about the
  metadata, and a repeat would restate it
  identically.
- `AndroidMediaDecoderSource` gains an
  `onTimedMetadata` callback, a
  per-decoder
  `VideoStanding.timedMetadataReported`
  flag, and
  `player.setOnTimedMetaDataAvailableListener`
  beside the timed-text listener,
  before `prepareAsync`
  (SDK-verified via javap against
  android-37: `void
  onTimedMetaDataAvailable(MediaPlayer,
  TimedMetaData)` and `void
  setOnTimedMetaDataAvailableListener(...)`;
  api-versions.xml puts both since
  API 23, below minSdk 29, so no
  gate owed). It reports
  first-per-decoder, current only; the
  timed metadata is never read
  (all lambda parameters unnamed), so
  nothing is retained, shown or
  logged, and the decoder is NOT
  stopped either: timed metadata is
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
- `QuestVrActivity` wires `onTimedMetadata`
  panel-else-touch exactly like
  `onTimedText`: the controls
  panel when it shows this object (not
  error-styled), else the touch status
  line. Moves nothing, sim never told.
- Harness section 514
  (`tools/ProbeHarnessMediaTimedMetadata.kt`),
  13 checks; the fixed verify.sh list
  gained the file (contents edited
  only).

## Not claimed

No player ran; whether Horizon OS's
MediaPlayer sends timed metadata for
media faces, and at what cadence, is a
device-run fact. Nothing here acts on
the metadata — it is reported once per
decoder and playback stands as it did;
reading the metadata to show it
would be a separate deliberate
decision. HOME/reload, Asset Blacklist
and downloads remain Joe's calls.


## Landing

Step landed Dec 17, 2026: remote
ed96b6d1c99fb4195212db5044d9dc3ea9815844,
tree e00dbdaa68d9db5af1e00e5144fcbce777b6113a
verified local = remote, sync gate OK,
standing 422 on ref-create, patch_ref
200, head re-read separately. Verify: one
run of the fixed verify.sh passed the
harness all PASS (6115 total, section
514's 13 checks included) and the Android
compile stage, then the native stage
stopped exit 127 — the NDK r27c tree is
gone from this VM (disk cleanup; no
download taken, source-only). This step
touches no native code, so the stages
covering it passed; the native check is
owed once an NDK stands again.
UNVERIFIED-ON-DEVICE.
