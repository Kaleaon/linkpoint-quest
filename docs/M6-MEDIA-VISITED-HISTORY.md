# M6 step 452 — media page visited history requested, reported

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Steps 420–451 closed the standing
WebView/WebChromeClient defaults one by
one; the remaining open defaults decide
or supply things. Grep confirmed this
one still stood open: no
`getVisitedHistory` anywhere in
app/src or tools. When the platform
asked which links count as visited, it
took the default answer silently: the
callback was never invoked with any
history, and the wearer had no word
back. Earlier steps set this getter
aside as one that supplies the visited
history; this step takes it without
supplying anything — the override
reports and does not invoke the
callback, exactly the platform default,
so what the page shows does not
change. Supplying history would be a
separate deliberate decision: it would
mean reading, retaining or handing over
visited URLs, none of which this step
does. The remaining open defaults still
decide things (`shouldInterceptRequest`
decides what the page gets,
`onJsTimeout` decides whether script
continues), and
`onGeolocationPermissionsHidePrompt`
stays not taken (step 442). HOME/reload,
Asset Blacklist and downloads staying
unsupported remain Joe's calls, unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure model beside step 451's:
  `MediaVisitedHistory` (REPORTED only
  for the first ask a decoder makes
  with a callback standing; repeats
  IGNORED; paused/objectMedia stated,
  changing nothing). An absent callback
  is IGNORED and does not spend the
  first report, mirroring step 449's
  absent quota updater: with nobody to
  answer there is no ask to report, and
  a later real ask still reports.
  Status lines: `FACE n HISTORY ASKED`
  / `PARCEL HISTORY ASKED`; IGNORED
  formats as the empty string and is
  never shown. First-per-decoder is the
  steps 440–443 and 445–451 reasoning
  at this getter's cadence: the platform
  may ask more than once, and the line
  carries no per-link content, so
  reporting every one would restate the
  identical content-free line over
  whatever stands there. Only the
  callback's presence enters the model;
  no URL is read, retained, shown or
  logged. A replaced decoder is a new
  page and reports afresh.
- `AndroidMediaDecoderSource`: the
  standing `WebChromeClient` gains
  `getVisitedHistory` (signature
  verified against the SDK android.jar:
  `void getVisitedHistory(
  ValueCallback<String[]>)`; the Kotlin
  override takes
  `ValueCallback<Array<String>>?`,
  `ValueCallback` already imported;
  placed after step 451's
  `getVideoLoadingProgressView` at the
  end of the standing chrome client, so
  earlier harness source spans that now
  include this override still hold). It
  does not invoke the callback — the
  platform default — so no history is
  supplied. It does NOT stop the
  decoder either: an unanswered history
  ask is information, not a refusal, and
  `onReceivedError` remains transport
  death. The reported flag lives on the
  per-decoder `WebStanding`, so a
  replaced decoder (an accepted
  navigation, step 418) starts fresh
  and its first ask reports, while
  repeats on the same decoder stay
  silent. Only a current decoder's
  REPORTED ask records the flag and
  reports through the new
  `onVisitedHistory` callback; stale/
  repeat/absent silent (a stale decoder
  still gets the same unanswered
  callback). The step-418 transport's
  chrome client gains the same override
  and leaves it unanswered without
  reporting: the capture stands (no
  history is not a refusal, unlike steps
  435–437), it is not reported either
  (it would misstate the face), and
  nothing is read at all.
- `QuestVrActivity` wires
  `onVisitedHistory` panel-else-touch
  exactly like `onVideoProgress`: the
  controls panel when it shows this
  object (not error-styled), else the
  touch status line. Moves nothing, sim
  never told.
- Harness section 506
  (`tools/ProbeHarnessMediaVisitedHistory.kt`),
  12 checks; the fixed verify.sh list
  gained the file (contents edited
  only). One earlier span needed
  narrowing: step 449's quota
  "only presence read" check read to
  the end of the standing client and
  forbade the substring `site`, which
  `getVisitedHistory` itself contains,
  so its span now ends at step 450's
  override — the quota body it guards
  is unchanged.

## Not claimed

No WebView ran; whether Horizon OS's
WebView asks for the visited history
for media pages, and at what cadence,
is a device-run fact. Nothing here
supplies, reads or otherwise acts on
any visited history — it is reported,
and the default answer stands;
supplying history would be a separate
deliberate decision. HOME/reload,
Asset Blacklist and downloads remain
Joe's calls.

## Landing

Step landed Dec 17, 2026: remote
bef4e0c2e315cad6b78aaf029453eea0c41b6fe1,
tree de3043945aeae4ffce9c6a50895057b0da19dee5
verified local = remote, sync gate OK,
422 ref-create standing, patch_ref 200,
head re-read separately. Verify: a
first run of the fixed verify.sh failed
four checks — the quota span above, the
activity span (the handler had landed
in the wrong place and was moved beside
step 451's), and two connect checks
that passed on the re-run; a second
identical run passed the harness all
PASS (6012 total, section 506's 12
checks included) and the Android
compile stage, then the native stage
stopped exit 127 — the NDK r27c tree
is gone from this VM (disk cleanup;
no download taken, source-only). This
step touches no native code, so the
stages covering it passed; the native
check is owed once an NDK stands again.
UNVERIFIED-ON-DEVICE.
