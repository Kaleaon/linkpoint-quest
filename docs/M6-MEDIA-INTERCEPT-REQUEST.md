# M6 step 454 — media page load offered for interception, reported

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Steps 420–453 closed the standing
WebView/WebChromeClient defaults one by
one; this was the last open default that
decides things. Grep confirmed it still
stood open: no `shouldInterceptRequest`
anywhere in app/src or tools. When the
platform offered each load a page makes
for interception, it took its default
answer silently: null, the load proceeds
exactly as the platform would have loaded
it, and the wearer had no word back.
Earlier steps set this callback aside as
one that decides what the page gets;
this step takes it without deciding
anything new — the override reports and
returns null, exactly the platform
default, so what the page loads does not
change. Supplying a response of our own,
which is what interception means, would
be a separate deliberate decision, none
of which this step takes. With this, no
open decide-things default remains;
`onGeolocationPermissionsHidePrompt`
stays not taken (step 442). HOME/reload,
Asset Blacklist and downloads staying
unsupported remain Joe's calls, unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure model beside step 453's:
  `MediaInterceptRequest` (REPORTED only
  for the first present request a decoder
  reports; an absent request IGNORED
  without spending the first report,
  mirroring steps 449 and 452; repeats
  IGNORED; paused/objectMedia stated,
  changing nothing). Only the request's
  presence enters the model — never its
  URL, method or headers. Status lines:
  `FACE n LOAD NOT INTERCEPTED` /
  `PARCEL LOAD NOT INTERCEPTED`; IGNORED
  formats as the empty string and is
  never shown. First-per-decoder is the
  steps 440–453 reasoning at this
  callback's cadence, and it matters most
  here: the platform asks for every load
  a page makes, and the line carries no
  per-request content, so reporting every
  one would restate the identical
  content-free line over whatever stands
  there, at load cadence. A replaced
  decoder is a new page and reports
  afresh.
- `AndroidMediaDecoderSource`: the
  standing `WebViewClient` gains
  `shouldInterceptRequest` (signature
  verified against the SDK android.jar:
  `WebResourceResponse
  shouldInterceptRequest(WebView,
  WebResourceRequest)`; the Kotlin
  override returns `WebResourceResponse?`,
  placed after step 446's
  `onUnhandledKeyEvent` at the end of the
  standing view client, so earlier harness
  source spans that now include this
  override still hold). It returns null —
  the platform default — so every load
  proceeds exactly as before. It does NOT
  stop the decoder either: an offered
  load is information, not a refusal, and
  `onReceivedError` remains transport
  death. Unlike the earlier callbacks,
  the platform asks this one off the main
  thread, possibly for many loads at
  once, so the first report is claimed
  under the decoder's lock — exactly one
  caller wins it — and the report itself
  is posted back to the main thread,
  where a decoder replaced meanwhile
  reports nothing; the null answer never
  waits on any of that. The reported flag
  lives on the per-decoder `WebStanding`,
  so a replaced decoder (an accepted
  navigation, step 418) starts fresh and
  its first present request reports, while
  repeats on the same decoder stay silent.
  The step-418 transport's view client
  gains the same override and answers
  null without reporting: the capture
  stands (null is the default, not a
  refusal, unlike steps 435–437), it is
  not reported either (it would misstate
  the face), and nothing is read at all.
- `QuestVrActivity` wires
  `onInterceptRequest` panel-else-touch
  exactly like `onJsTimeout`: the controls
  panel when it shows this object (not
  error-styled), else the touch status
  line. Moves nothing, sim never told.
- Harness section 508
  (`tools/ProbeHarnessMediaInterceptRequest.kt`),
  13 checks; the fixed verify.sh list
  gained the file (contents edited
  only).

## Not claimed

No WebView ran; whether Horizon OS's
WebView offers loads for interception
for media pages, and at what cadence, is
a device-run fact. Nothing here
intercepts, blocks, rewrites or otherwise
acts on a load — it is reported once per
decoder, and the default answer stands;
supplying a response would be a separate
deliberate decision. HOME/reload, Asset
Blacklist and downloads remain Joe's
calls.

## Landing

Step landed Dec 17, 2026: remote
b96ee27520939ccee361a1d3662ec6b98a243720,
tree 35f87db70d57baaddf17334b1e1f9948fcf132f3
verified local = remote, sync gate OK,
standing 422 on ref-create, patch_ref
200, head re-read separately. Verify: a
first run of the fixed verify.sh passed
section 508's 13 checks but failed one
earlier transport-span check — step
448's span now includes this step's
transport override, whose comment
carried a word that span forbids;
reworded. A second identical run passed
the harness all PASS (6037 total,
section 508's 13 checks included) and
the Android compile stage, then the
native stage stopped exit 127 — the
NDK r27c tree is gone from this VM
(disk cleanup; no download taken,
source-only). This step touches no
native code, so the stages covering
it passed; the native check is owed
once an NDK stands again.
UNVERIFIED-ON-DEVICE.
