# M6 step 446 — media page unhandled key reported

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Steps 420–445 closed the standing
WebView/WebChromeClient defaults one by
one; grep confirmed this one still stood
open: no `onUnhandledKeyEvent` anywhere
in app/src. The platform's word that a
key sent to a media page went unhandled
by it took the default: silently
dropped, so the wearer typing at a face
that ignored the key had no word back.
It was picked over the other open
defaults because it is purely
informational — a void callback with no
decision to make — where
`shouldInterceptRequest` and
`shouldOverrideKeyEvent` decide what
the page gets, `onJsTimeout` decides
whether script continues,
`onExceededDatabaseQuota` decides
storage, and the
`getDefaultVideoPoster` /
`getVideoLoadingProgressView` /
`getVisitedHistory` getters supply a
view or the visited history. The
security-bearing callbacks (client
cert, safe browsing, form resubmission,
JS dialogs) already stand handled in
earlier steps. `onPermissionRequestCanceled`
also stands open and was deliberately
not taken this run — one default per
step; `onGeolocationPermissionsHidePrompt`
stays not taken (step 442).
`onRenderProcessResponsive` /
`onRenderProcessUnresponsive` are not
`WebViewClient` methods in the
android-36 SDK at all. HOME/reload,
Asset Blacklist and downloads staying
unsupported remain Joe's calls, unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure model beside step 445's:
  `MediaUnhandledKey` (REPORTED only
  for the first present event a decoder
  makes; repeats and an absent event
  IGNORED; paused/objectMedia stated,
  changing nothing). Status lines:
  `FACE n KEY UNHANDLED` /
  `PARCEL KEY UNHANDLED`; IGNORED
  formats as the empty string and is
  never shown. First-per-decoder is
  the steps 440–443 and 445 reasoning
  at this callback's cadence: the
  platform may fire once per key
  press, and the line carries no
  per-key content, so reporting every
  press would restate the identical
  content-free line over whatever
  stands there. Only the event's
  presence enters the model — which
  key it was is never read, retained,
  shown or logged. An absent event
  does not spend the first report. A
  replaced decoder is a new page and
  its first present event reports
  afresh.
- `AndroidMediaDecoderSource`: the
  standing `WebViewClient` gains
  `onUnhandledKeyEvent` (signature
  verified against the SDK android.jar:
  `onUnhandledKeyEvent(WebView,
  KeyEvent)`; parameter named
  `pressed`, so earlier harness source
  spans that now include this override
  still hold). It does NOT stop the
  decoder — an unhandled key is
  information, not a refusal, and
  `onReceivedError` remains transport
  death. The reported flag lives on
  the per-decoder `WebStanding`, so a
  replaced decoder (an accepted
  navigation, step 418) starts fresh
  and its first present event reports,
  while repeats on the same decoder
  stay silent. Only a current
  decoder's REPORTED event records the
  flag and reports through the new
  `onUnhandledKey` callback;
  stale/repeat/absent silent. The
  step-421 transport gains the same
  override and ignores it whole: the
  capture stands (an unhandled key is
  not a refusal, unlike steps
  435–437), it is not reported either
  (it would misstate the face), and
  the event is not read at all.
- `QuestVrActivity` wires
  `onUnhandledKey` panel-else-touch
  exactly like `onResourceLoad`: the
  controls panel when it shows this
  object (not error-styled), else the
  touch status line. Moves nothing,
  sim never told.
- Harness section 500
  (`tools/ProbeHarnessMediaUnhandledKey.kt`),
  14 checks; the fixed verify.sh list
  gained the file (contents edited
  only).

## Not claimed

No WebView ran; whether Horizon OS's
WebView delivers unhandled-key events
for keys dispatched to media pages, and
at what cadence, is a device-run fact.
Nothing here retries, reroutes or
otherwise acts on the key — it is
reported, not re-delivered; naming
which key went unhandled would be a
separate deliberate step, and the event
stays unread beyond its presence.
`onPermissionRequestCanceled` remains
an open default for a later step.
HOME/reload, Asset Blacklist and
downloads remain Joe's calls.

## Landing

Step landed Dec 17, 2026: remote
263aca338be3f7dc88ae11534e501b7f57896147,
tree f3e116f90b9fc409f424b8ca7aecdbe62a65487f
verified local = remote, sync gate OK,
422 ref-create standing, patch_ref 200,
head re-read separately. Verify: a
first run of the fixed verify.sh was
killed (SIGTERM) during the harness
compile, no result; the second run
passed the harness all PASS (5933
total, section 500's 14 checks
included) and the Android compile
stage, then the native stage stopped
exit 127 — the NDK r27c tree is gone
from this VM (disk cleanup; no
download taken, source-only). This
step touches no native code, so the
stages covering it passed; the
native check is owed once an NDK
stands again. UNVERIFIED-ON-DEVICE.
