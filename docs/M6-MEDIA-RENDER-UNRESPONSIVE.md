# M6 step 455 — media page renderer unresponsive, reported

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Step 454 closed the last open
decide-things WebViewClient/
WebChromeClient default;
`onGeolocationPermissionsHidePrompt`
stays not taken (step 442). The next
open surface beside them is the render
process client: grep confirmed no
`WebViewRenderProcessClient` /
`setWebViewRenderProcessClient` anywhere
in app/src or tools. When the platform
found a media page's renderer
unresponsive — a long blocking task such
as script — the word went nowhere and
the wearer had no word back. The
platform takes no action of its own on
that call; an app may choose to end the
renderer, which would be a separate
deliberate decision, none of which this
step takes. This step only reports,
deciding nothing new (steps 448–454
reasoning), so the page stands exactly
as before, free to become responsive
again. The client is API 29+, and this
app's minSdk is 29, so no version gate
is owed. HOME/reload, Asset Blacklist
and downloads staying unsupported remain
Joe's calls, unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure model beside step 454's:
  `MediaRenderUnresponsive` (REPORTED
  only for the first unresponsive call a
  decoder reports; repeats IGNORED;
  paused/objectMedia stated, changing
  nothing). There is no absent case: the
  renderer argument may be absent in
  single-process mode, but it is never
  read, so its presence does not enter
  the model. Status lines:
  `FACE n RENDERER UNRESPONSIVE` /
  `PARCEL RENDERER UNRESPONSIVE`; IGNORED
  formats as the empty string and is
  never shown. First-per-decoder is the
  steps 440–454 reasoning at this
  callback's cadence: the platform
  repeats the call at intervals while
  the renderer stays unresponsive, and
  the line carries no per-call content,
  so reporting every one would restate
  the identical content-free line over
  whatever stands there. A replaced
  decoder is a new page and reports
  afresh.
- `AndroidMediaDecoderSource`: the
  standing page gains a
  `WebViewRenderProcessClient`
  (signatures verified against the SDK
  android.jar: `void
  onRenderProcessUnresponsive(WebView,
  WebViewRenderProcess)` and `void
  onRenderProcessResponsive(WebView,
  WebViewRenderProcess)`; the Kotlin
  overrides take a non-null view and a
  nullable renderer, set after the
  standing view client). The
  unresponsive override reports
  first-per-decoder, current decoders
  only; the renderer is neither ended
  nor read, and the decoder is NOT
  stopped either: an unresponsive
  renderer is information, not a
  refusal, and `onReceivedError` /
  `onRenderProcessGone` remain transport
  death. The responsive override reports
  nothing: recovery needs no word back.
  The reported flag lives on the
  per-decoder `WebStanding`, so a
  replaced decoder (an accepted
  navigation, step 418) starts fresh and
  its first call reports, while repeats
  on the same decoder stay silent. The
  step-418 transport gains the same
  client with both overrides empty,
  ignored whole: the capture stands, it
  is not reported either (it would
  misstate the face), and nothing is
  read at all.
- `QuestVrActivity` wires
  `onRenderUnresponsive` panel-else-touch
  exactly like `onInterceptRequest`: the
  controls panel when it shows this
  object (not error-styled), else the
  touch status line. Moves nothing, sim
  never told.
- Harness section 509
  (`tools/ProbeHarnessMediaRenderUnresponsive.kt`),
  13 checks; the fixed verify.sh list
  gained the file (contents edited
  only).

## Not claimed

No WebView ran; whether Horizon OS's
WebView calls a render process client
for media pages, and at what cadence,
is a device-run fact. Nothing here ends,
restarts or otherwise acts on a
renderer — it is reported once per
decoder, and the page stands as before;
ending a renderer would be a separate
deliberate decision. HOME/reload, Asset
Blacklist and downloads remain Joe's
calls.

## Landing

Step landed Dec 17, 2026: remote
c56be2d9d912d8317d6a6979a3ff9abc4ea69466,
tree 5d9a056c9df88478a0ad6782e43d5ae8829b454f
verified local = remote, sync gate OK,
standing 422 on ref-create, patch_ref
200, head re-read separately. Verify: a
single run of the fixed verify.sh passed
the harness all PASS (6050 total,
section 509's 13 checks included) and
the Android compile stage, then the
native stage stopped exit 127 — the
NDK r27c tree is gone from this VM
(disk cleanup; no download taken,
source-only). This step touches no
native code, so the stages covering
it passed; the native check is owed
once an NDK stands again.
UNVERIFIED-ON-DEVICE.
