# M6 step 464 — media DRM info, reported

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Step 463 reported the VIDEO decoder's
routing change and left the DRM
listeners not taken, on the grounds
that DRM preparation is a behaviour
this shell has never started. A fresh
survey of the remaining surfaces split
that call the same way routing split:
grep confirmed no
`setOnDrmInfoListener` anywhere in
app/src or tools, and the DRM call
divides cleanly in two. Reporting the
fact that DRM info arrived is this
pattern; reading the info (the schemes
it names), preparing DRM, key
requests and responses, provisioning,
the prepared listener and the config
helper are the DRM-preparation
surface, and none of that is taken
here — no DRM preparation is started.
When the platform told the player the
stream carried DRM info, the word went
nowhere, and a wearer whose stream was
DRM-bearing had no word back that the
player had even been told. The call
carries the info itself; taken
honestly, it is not read, stored or
shown — which schemes a stream names
is content this shell has never
carried (steps 448–463 never read
codes, percents, URLs, titles,
dimensions, text, metadata, subtitle
data, timestamps or routes). Only the
fact that the player reported DRM info
is reported, once per decoder; repeats
stay silent rather than restating the
identical content-free line over
whatever stands there. Nothing is
decided new: playback is not paused,
seeked or stopped, and stands exactly
as before (steps 448–463 reasoning).
`setOnDrmPreparedListener` and the
rest of the DRM-preparation surface
remain not taken: whether this shell
ever prepares DRM is its own
deliberate call.
`onGeolocationPermissionsHidePrompt`
stays not taken (step 442).
HOME/reload, Asset Blacklist and
downloads staying unsupported remain
Joe's calls, unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure model beside step 463's:
  `MediaDrmInfo` (REPORTED only for
  the first DRM info a decoder
  reports; repeats IGNORED;
  paused/objectMedia stated, changing
  nothing). There is no absent case:
  the info is always delivered but is
  never read, so it does not enter
  the model. Status lines:
  `FACE n DRM INFO` /
  `PARCEL DRM INFO`; IGNORED formats
  as the empty string and is never
  shown. First-per-decoder is the
  steps 440–463 reasoning: the line
  carries nothing about the info, and
  a repeat would restate it
  identically.
- `AndroidMediaDecoderSource` gains an
  `onDrmInfo` callback, a per-decoder
  `VideoStanding.drmInfoReported`
  flag, and
  `player.setOnDrmInfoListener` beside
  the routing-change listener, before
  `prepareAsync` (SDK-verified via
  javap against android-37: `void
  onDrmInfo(MediaPlayer,
  MediaPlayer$DrmInfo)` and `void
  setOnDrmInfoListener(
  OnDrmInfoListener)`; api-versions.xml
  puts the listener since API 26,
  below minSdk 29, so no gate owed).
  It reports first-per-decoder,
  current only; the info is never
  read (both lambda parameters are
  unnamed), so nothing is retained,
  shown or logged, no DRM preparation
  is started, and the decoder is NOT
  stopped either: DRM info is
  information, not a refusal, and the
  error listener remains transport
  death. The reported flag lives on
  the per-decoder `VideoStanding`, so
  a replaced decoder starts fresh and
  its first call reports, while
  repeats on the same decoder stay
  silent. There is no transport
  analogue: the new-window transport
  is a WebView, not a player, so
  nothing there is ignored or
  reported.
- `QuestVrActivity` wires `onDrmInfo`
  panel-else-touch exactly like
  `onRoutingChange`: the controls
  panel when it shows this object
  (not error-styled), else the touch
  status line. Moves nothing, sim
  never told.
- Harness section 518
  (`tools/ProbeHarnessMediaDrmInfo.kt`),
  13 checks; the fixed verify.sh list
  gained the file (contents edited
  only, invocation unchanged).

## Still owed

First run on a Quest: whether
MediaPlayer sends DRM info for media
faces, and at what cadence, is a
device-run fact. Nothing here acts on
the info — it is reported once per
decoder, no DRM preparation is
started, and playback stands as it
did; preparing DRM would be a
separate deliberate decision.
HOME/reload, Asset Blacklist and
downloads remain Joe's calls.

## Landing

Step landed Dec 17, 2026: remote
8d7e26a9c442acab4903e6dcd8ad270fda34b9de,
tree ebe7a698180bb0cfecf3a00d281f9588494611e1
verified local = remote, sync gate OK,
standing 422 on ref-create, patch_ref
200, head re-read separately. Verify:
the run passed the harness (6167
total, section 518's 13 checks
included) and the Android compile
stage, then the native stage stopped
exit 127 — the NDK r27c tree is gone
from this VM (disk cleanup; no
download taken, source-only). This
step touches no native code, so the
stages covering it passed; the native
check is owed once an NDK stands
again. UNVERIFIED-ON-DEVICE.
