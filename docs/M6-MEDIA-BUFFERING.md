# M6 step 457 — media buffering, reported

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Step 456 reported the VIDEO decoder's
player info calls and left the
buffering-percent and video-size
listeners as separate content-bearing
decisions. Grep confirmed no
`setOnBufferingUpdateListener` anywhere
in app/src or tools: when the platform
told the player how much had buffered,
the word went nowhere, and a wearer
watching a stalled face had no word
back that buffering was even under way.
This listener differs from step 456's:
the call carries a measurement, the
buffered percent, not just a code.
Taken honestly, the measurement itself
is not read, stored or shown — a
percent on a status line would be
noise at this call's cadence, and it
is content this shell has never
carried (steps 448–456 never read
codes, URLs or titles). Only the fact
that the player is buffering is
reported, once per decoder; the
repeats the platform sends as the
percent climbs stay silent rather than
restating the identical content-free
line over whatever stands there.
Nothing is decided new: playback is
not paused, seeked or stopped, and
stands exactly as before (steps
448–456 reasoning). The video-size
listener stays a separate decision,
not taken here.
`onGeolocationPermissionsHidePrompt`
stays not taken (step 442).
HOME/reload, Asset Blacklist and
downloads staying unsupported remain
Joe's calls, unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure model beside step 456's:
  `MediaBuffering` (REPORTED only for
  the first buffering update a decoder
  reports; repeats IGNORED;
  paused/objectMedia stated, changing
  nothing). There is no absent case:
  the percent is always present but is
  never read, so it does not enter the
  model. Status lines:
  `FACE n BUFFERING` /
  `PARCEL BUFFERING`; IGNORED
  formats as the empty string and is
  never shown. First-per-decoder is
  the steps 440–456 reasoning at this
  call's higher cadence: the line
  carries nothing about the update,
  and a repeat would restate it
  identically.
- `AndroidMediaDecoderSource` gains an
  `onBuffering` callback, a
  per-decoder
  `VideoStanding.bufferingReported`
  flag, and
  `player.setOnBufferingUpdateListener`
  beside the info and seek-complete
  listeners, before `prepareAsync`
  (SDK-verified via javap against
  android-37: `void
  onBufferingUpdate(MediaPlayer, int)`
  and `void
  setOnBufferingUpdateListener(...)`;
  no gate owed). It reports
  first-per-decoder, current only; the
  percent is never read (both lambda
  parameters unnamed), so nothing is
  retained, shown or logged, and the
  decoder is NOT stopped either:
  buffering is information, not a
  refusal, and the error listener
  remains transport death. The
  reported flag lives on the
  per-decoder `VideoStanding`, so a
  replaced decoder starts fresh and
  its first call reports, while repeats
  on the same decoder stay silent.
  There is no transport analogue: the
  new-window transport is a WebView,
  not a player, so nothing there is
  ignored or reported.
- `QuestVrActivity` wires `onBuffering`
  panel-else-touch exactly like
  `onPlayerInfo`: the controls
  panel when it shows this object (not
  error-styled), else the touch status
  line. Moves nothing, sim never told.
- Harness section 511
  (`tools/ProbeHarnessMediaBuffering.kt`),
  13 checks; the fixed verify.sh list
  gained the file (contents edited
  only).

## Not claimed

No player ran; whether Horizon OS's
MediaPlayer sends buffering updates
for media faces, and at what cadence,
is a device-run fact. Nothing here
acts on an update — it is reported
once per decoder and playback stands
as it did; reading the percent to
show progress, or acting on it, would
be a separate deliberate decision.
HOME/reload, Asset Blacklist and
downloads remain Joe's calls.

## Landing

Step landed Dec 17, 2026: remote
b36fa1dfd3328eae3965482618f4842c8aef3504,
tree d4c9cacc74db5d3b42621681389e262f7082317b
verified local = remote, sync gate OK,
standing 422 on ref-create, patch_ref
200, head re-read separately. Verify: a
single run of the fixed verify.sh passed
the harness all PASS (6076 total,
section 511's 13 checks included) and
the Android compile stage, then the
native stage stopped exit 127 — the
NDK r27c tree is gone from this VM
(disk cleanup; no download taken,
source-only). This step touches no
native code, so the stages covering
it passed; the native check is owed
once an NDK stands again.
UNVERIFIED-ON-DEVICE.
