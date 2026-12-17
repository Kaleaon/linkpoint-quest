# M6 step 463 — media routing change, reported

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Step 462 reported the VIDEO decoder's
media-time discontinuity and left the
DRM listeners and the routing listener
not taken, routing on the grounds that
it belongs with an audio-output
surface. A fresh survey of the
remaining surfaces split that call:
grep confirmed no
`addOnRoutingChangedListener` anywhere
in app/src or tools, and the routing
listener divides cleanly in two.
Reporting the fact of a change is this
pattern; reading the route, naming a
device, or choosing a preferred device
is the audio-output surface, and none
of that is taken here. When the
platform told the player its audio
output route had changed, the word
went nowhere, and a wearer whose sound
had just moved had no word back that a
change had even been reported. The
call carries the router; taken
honestly, it is not read, stored or
shown — which device audio goes to is
content this shell has never carried
(steps 448–462 never read codes,
percents, URLs, titles, dimensions,
text, metadata, subtitle data or
timestamps). Only the fact that the
player reported a routing change is
reported, once per decoder; repeats
stay silent rather than restating the
identical content-free line over
whatever stands there. Nothing is
decided new: playback is not paused,
seeked or stopped, and stands exactly
as before (steps 448–462 reasoning).
The DRM listeners
(`setOnDrmInfoListener` /
`setOnDrmPreparedListener`) remain not
taken: DRM preparation is a behaviour
this shell has never started, and
whether it ever should is its own
deliberate call.
`onGeolocationPermissionsHidePrompt`
stays not taken (step 442).
HOME/reload, Asset Blacklist and
downloads staying unsupported remain
Joe's calls, unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure model beside step 462's:
  `MediaRoutingChange` (REPORTED
  only for the first routing change a
  decoder reports; repeats IGNORED;
  paused/objectMedia stated, changing
  nothing). There is no absent case:
  the router is always delivered but
  is never read, so it does not enter
  the model. Status lines:
  `FACE n ROUTING CHANGE` /
  `PARCEL ROUTING CHANGE`; IGNORED
  formats as the empty string and is
  never shown. First-per-decoder is
  the steps 440–462 reasoning: the
  line carries nothing about the
  route, and a repeat would restate
  it identically.
- `AndroidMediaDecoderSource` gains an
  `onRoutingChange` callback, a
  per-decoder
  `VideoStanding.routingChangeReported`
  flag, and
  `player.addOnRoutingChangedListener`
  beside the time-discontinuity
  listener, before `prepareAsync`
  (SDK-verified via javap against
  android-37: `void
  onRoutingChanged(AudioRouting)` and
  `void addOnRoutingChangedListener(
  OnRoutingChangedListener, Handler)`;
  api-versions.xml puts the listener
  since API 24, below minSdk 29, so no
  gate owed). Unlike the set-on
  listeners this one is an add-on with
  a Handler; a null handler posts on
  the main thread, like the others. It
  reports first-per-decoder, current
  only; the router is never read (the
  lambda parameter is unnamed), so
  nothing is retained, shown or
  logged, and the decoder is NOT
  stopped either: a route change is
  information, not a refusal, and the
  error listener remains transport
  death. No preferred device is set
  and no routed device is queried.
  The reported flag lives on the
  per-decoder `VideoStanding`, so a
  replaced decoder starts fresh and
  its first call reports, while
  repeats on the same decoder stay
  silent. There is no transport
  analogue: the new-window transport
  is a WebView, not a player, so
  nothing there is ignored or
  reported.
- `QuestVrActivity` wires
  `onRoutingChange` panel-else-touch
  exactly like `onTimeDiscontinuity`:
  the controls panel when it shows
  this object (not error-styled), else
  the touch status line. Moves
  nothing, sim never told.
- Harness section 517
  (`tools/ProbeHarnessMediaRoutingChange.kt`),
  13 checks; the fixed verify.sh list
  gained the file (contents edited
  only, invocation unchanged).

## Still owed

First run on a Quest: whether
MediaPlayer sends routing changes for
media faces, and at what cadence, is
a device-run fact. Nothing here acts
on the change — it is reported once
per decoder and playback stands as it
did; naming or choosing an audio
device would be a separate deliberate
decision. HOME/reload, Asset
Blacklist and downloads remain Joe's
calls.

## Landing

Step landed Dec 17, 2026: remote
9e5223c51be6647163082ee600473e692dbc4dfa,
tree deab17ddc54e9879f6362bc19e382d5ac045d68e
verified local = remote, sync gate OK,
standing 422 on ref-create, patch_ref
200, head re-read separately. Verify:
the run passed the harness (6154
total, section 517's 13 checks
included) and the Android compile
stage, then the native stage stopped
exit 127 — the NDK r27c tree is gone
from this VM (disk cleanup; no
download taken, source-only). This
step touches no native code, so the
stages covering it passed; the native
check is owed once an NDK stands
again. UNVERIFIED-ON-DEVICE.
