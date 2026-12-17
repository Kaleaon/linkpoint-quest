# M6 step 456 — media player info, reported

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Steps 448–455 closed the WebViewClient/
WebChromeClient defaults and the render
process client; `onGeolocationPermissions-
HidePrompt` stays not taken (step 442).
The remaining WebView candidates do not
fit: `setFindListener` only fires after a
`findAllAsync` this shell never calls,
`setPictureListener` is deprecated, the
app-cache quota call is absent from the
SDK android.jar, and the deprecated
overloads (console, error, intercept)
are dead under the newer overrides
already standing. The next open surface
beside them is the VIDEO decoder's
`MediaPlayer`: prepared, error,
seek-complete and completion listeners
stood, but grep confirmed no
`setOnInfoListener` anywhere in app/src
or tools. When the platform had an info
or a warning about the media or its
playback — buffering, a lagging video
track, metadata — the word was
discarded and the wearer had no word
back. The platform's own terms are
exact: returning false, or having no
info listener at all, discards the
info. This step only reports and still
returns false, deciding nothing new
(steps 448–455 reasoning), so playback
stands exactly as before. The buffering-
percent and video-size listeners are
content-bearing measurements, separate
decisions, not taken here. HOME/reload,
Asset Blacklist and downloads staying
unsupported remain Joe's calls, unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure model beside step 455's:
  `MediaPlayerInfo` (REPORTED only for
  the first info call a decoder reports;
  repeats IGNORED; paused/objectMedia
  stated, changing nothing). There is
  no absent case: the info and extra
  codes are always present but are
  never read, so they do not enter the
  model. Status lines:
  `FACE n PLAYER INFO` /
  `PARCEL PLAYER INFO`; IGNORED
  formats as the empty string and is
  never shown. First-per-decoder is
  the steps 440–455 reasoning at this
  callback's cadence: the platform may
  repeat the call for one decoder, and
  the line carries no per-call content,
  so reporting every one would restate
  the identical content-free line over
  whatever stands there. A replaced
  decoder is a new player and reports
  afresh.
- `AndroidMediaDecoderSource`: the
  VIDEO decoder's player gains an info
  listener (signature verified against
  the SDK android.jar: `boolean
  onInfo(MediaPlayer, int, int)` via
  `setOnInfoListener`, registered
  beside the error listener, before
  `prepareAsync`). It reports
  first-per-decoder, current decoders
  only; the codes are never read, the
  answer stays false so the info is
  discarded exactly as having no
  listener discarded it, and the
  decoder is NOT stopped either: a
  player info is information, not a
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
- `QuestVrActivity` wires `onPlayerInfo`
  panel-else-touch exactly like
  `onRenderUnresponsive`: the controls
  panel when it shows this object (not
  error-styled), else the touch status
  line. Moves nothing, sim never told.
- Harness section 510
  (`tools/ProbeHarnessMediaPlayerInfo.kt`),
  13 checks; the fixed verify.sh list
  gained the file (contents edited
  only).

## Not claimed

No player ran; whether Horizon OS's
MediaPlayer sends info calls for media
faces, and at what cadence, is a
device-run fact. Nothing here acts on
an info — it is reported once per
decoder, discarded as before, and
playback stands as it did; reading the
codes to distinguish buffering from a
lagging track would be a separate
deliberate decision. HOME/reload,
Asset Blacklist and downloads remain
Joe's calls.

## Landing

Step landed Dec 17, 2026: remote
460047b6ccc9495911910ee862ef212bd7ae83a4,
tree 0bfc8a5bf4e673df1adada94f5cb0a649a4c44e6
verified local = remote, sync gate OK,
standing 422 on ref-create, patch_ref
200, head re-read separately. Verify: a
single run of the fixed verify.sh passed
the harness all PASS (6063 total,
section 510's 13 checks included) and
the Android compile stage, then the
native stage stopped exit 127 — the
NDK r27c tree is gone from this VM
(disk cleanup; no download taken,
source-only). This step touches no
native code, so the stages covering
it passed; the native check is owed
once an NDK stands again.
UNVERIFIED-ON-DEVICE.
