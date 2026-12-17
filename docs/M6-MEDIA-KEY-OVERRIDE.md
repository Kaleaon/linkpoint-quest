# M6 step 448 — media page offered key reported

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Steps 420–447 closed the standing
WebView/WebChromeClient defaults one by
one; grep confirmed this one still stood
open: no `shouldOverrideKeyEvent`
anywhere in app/src. The platform's
offer of a key to the host before the
page took the default answer silently:
not handled here, the page gets it, and
the wearer had no word back. Earlier
steps set this callback aside as one
that decides what the page gets; this
step takes it without deciding
anything new — the override reports and
returns false, the platform default, so
what the page receives does not change.
Handling a key here instead would be a
separate deliberate step. The remaining
open defaults still decide things
(`shouldInterceptRequest` decides what
the page gets, `onJsTimeout` decides
whether script continues,
`onExceededDatabaseQuota` decides
storage, the `getDefaultVideoPoster` /
`getVideoLoadingProgressView` /
`getVisitedHistory` getters supply a
view or the visited history), and
`onGeolocationPermissionsHidePrompt`
stays not taken (step 442). HOME/reload,
Asset Blacklist and downloads staying
unsupported remain Joe's calls, unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure model beside step 447's:
  `MediaKeyOverride` (REPORTED only for
  the first present event a decoder
  makes; repeats and an absent event
  IGNORED; paused/objectMedia stated,
  changing nothing). Status lines:
  `FACE n KEY TO PAGE` /
  `PARCEL KEY TO PAGE`; IGNORED formats
  as the empty string and is never
  shown. First-per-decoder is the steps
  440–443 and 445–447 reasoning at this
  callback's cadence: the platform may
  fire once per key press, and the line
  carries no per-key content, so
  reporting every one would restate the
  identical content-free line over
  whatever stands there. Only the
  event's presence enters the model —
  which key it was is never read,
  retained, shown or logged. An absent
  event does not spend the first
  report. A replaced decoder is a new
  page and its first present event
  reports afresh.
- `AndroidMediaDecoderSource`: the
  standing `WebViewClient` gains
  `shouldOverrideKeyEvent` (signature
  verified against the SDK android.jar:
  `shouldOverrideKeyEvent(WebView,
  KeyEvent)` returning boolean;
  parameter named `offered`, so earlier
  harness source spans that now include
  this override still hold). It always
  returns false — the platform default
  — current or stale, so the page
  still gets the key exactly as before
  and the host handles nothing here.
  It does NOT stop the decoder either:
  an offered key is information, not a
  refusal, and `onReceivedError`
  remains transport death. The reported
  flag lives on the per-decoder
  `WebStanding`, so a replaced decoder
  (an accepted navigation, step 418)
  starts fresh and its first present
  event reports, while repeats on the
  same decoder stay silent. Only a
  current decoder's REPORTED event
  records the flag and reports through
  the new `onKeyOverride` callback;
  stale/repeat/absent silent. The
  step-418 transport's client gains the
  same override and ignores it whole,
  returning false likewise: the capture
  stands (an offered key is not a
  refusal, unlike steps 435–437), it is
  not reported either (it would
  misstate the face), and the event is
  not read at all.
- `QuestVrActivity` wires
  `onKeyOverride` panel-else-touch
  exactly like `onPermissionCanceled`:
  the controls panel when it shows this
  object (not error-styled), else the
  touch status line. Moves nothing, sim
  never told.
- Harness section 502
  (`tools/ProbeHarnessMediaKeyOverride.kt`),
  15 checks; the fixed verify.sh list
  gained the file (contents edited
  only).

## Not claimed

No WebView ran; whether Horizon OS's
WebView offers keys to the host for
media pages, and at what cadence, is a
device-run fact. Nothing here handles,
consumes or re-delivers the key — it is
reported, and the default answer
stands; naming which key it was would
be a separate deliberate step, and the
event stays unread beyond its
presence. HOME/reload, Asset Blacklist
and downloads remain Joe's calls.

## Landing

Step landed Dec 17, 2026: remote
d06a51615450c0b10b956f7586eb4fef2f68ccba,
tree 66cc4f7324a95ca2c8006b7f2092aac65a0eb358
verified local = remote, sync gate OK,
422 ref-create standing, patch_ref 200,
head re-read separately. Verify: a
preliminary invocation stopped on a
quote typo in the edited verify.sh list,
fixed before the first proper run; that
run passed section 502's 15 checks with
two failures — the unrelated GetMesh
fallback flake and the step-429
renderer-gone source span catching this
override's `return false` where it first
stood. The standing override moved
ahead of `onRenderProcessGone`, and the
second run passed the harness all PASS
(5962 total, section 502's 15 checks
included) and the Android compile
stage, then the native stage stopped
exit 127 — the NDK r27c tree is gone
from this VM (disk cleanup; no
download taken, source-only). This
step touches no native code, so the
stages covering it passed; the
native check is owed once an NDK
stands again. UNVERIFIED-ON-DEVICE.
