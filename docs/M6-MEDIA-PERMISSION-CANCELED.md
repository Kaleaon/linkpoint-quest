# M6 step 447 — media page permission request canceled reported

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Steps 420–446 closed the standing
WebView/WebChromeClient defaults one by
one; grep confirmed this one still stood
open: no `onPermissionRequestCanceled`
anywhere in app/src. The platform's word
that a permission request was canceled
(for example by a navigation) took the
default: silently dropped, so the wearer
had no word back. It was the open
default step 446 deliberately left for a
later step. Step 426 already refuses
each permission ask at once and reports
it by coarse kind; this is the separate
platform word that a request was
canceled, and it changes no refusal —
nothing is answered on the canceled
request, because the platform has
already canceled it. The remaining open
defaults decide things
(`shouldInterceptRequest` and
`shouldOverrideKeyEvent` decide what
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
  pure model beside step 446's:
  `MediaPermissionCanceled` (REPORTED
  only for the first present request a
  decoder makes; repeats and an absent
  request IGNORED; paused/objectMedia
  stated, changing nothing). Status
  lines: `FACE n PERMISSION CANCELED` /
  `PARCEL PERMISSION CANCELED`; IGNORED
  formats as the empty string and is
  never shown. First-per-decoder is
  the steps 440–443, 445 and 446
  reasoning at this callback's
  cadence: the platform may fire once
  per canceled request, and the line
  carries no per-request content, so
  reporting every one would restate
  the identical content-free line over
  whatever stands there. Only the
  request's presence enters the model
  — its origin and resources are never
  read, retained, shown or logged. An
  absent request does not spend the
  first report. A replaced decoder is
  a new page and its first present
  request reports afresh.
- `AndroidMediaDecoderSource`: the
  standing `WebChromeClient` gains
  `onPermissionRequestCanceled`
  (signature verified against the SDK
  android.jar:
  `onPermissionRequestCanceled(
  PermissionRequest)`; parameter named
  `canceled`, so earlier harness source
  spans that now include this override
  still hold). It does NOT stop the
  decoder — a canceled request is
  information, not a refusal, step
  426's refusal of each ask stands
  unchanged, and `onReceivedError`
  remains transport death. The
  reported flag lives on the
  per-decoder `WebStanding`, so a
  replaced decoder (an accepted
  navigation, step 418) starts fresh
  and its first present request
  reports, while repeats on the same
  decoder stay silent. Only a current
  decoder's REPORTED request records
  the flag and reports through the new
  `onPermissionCanceled` callback;
  stale/repeat/absent silent. The
  step-418 transport's chrome client
  gains the same override and ignores
  it whole: the capture stands (a
  canceled request is not a refusal,
  unlike steps 435–437), it is not
  reported either (it would misstate
  the face), and the request is not
  read at all.
- `QuestVrActivity` wires
  `onPermissionCanceled`
  panel-else-touch exactly like
  `onUnhandledKey`: the controls panel
  when it shows this object (not
  error-styled), else the touch status
  line. Moves nothing, sim never told.
- Harness section 501
  (`tools/ProbeHarnessMediaPermissionCanceled.kt`),
  14 checks; the fixed verify.sh list
  gained the file (contents edited
  only).

## Not claimed

No WebView ran; whether Horizon OS's
WebView delivers canceled-request
events for media pages — step 426
refuses each ask at once, so a
cancellation may be rare — and at what
cadence, is a device-run fact. Nothing
here grants, re-asks or otherwise acts
on the request — it is reported, not
answered; naming what was asked for
would be a separate deliberate step,
and the request stays unread beyond
its presence. HOME/reload, Asset
Blacklist and downloads remain Joe's
calls.

## Landing

Step landed Dec 17, 2026: remote
936205f90a638fd5ec32f52610b73f601a2cc09a,
tree adaf78a0a781d274bf1fb026b3424c12144909b9
verified local = remote, sync gate OK,
422 ref-create standing, patch_ref 200,
head re-read separately. Verify: a
first run of the fixed verify.sh passed
section 501's 14 checks with a sole
unrelated failure (connect failed
re-enter reports the crossing failure,
the step-444 flake); the second run
passed the harness all PASS (5947
total, section 501's 14 checks
included) and the Android compile
stage, then the native stage stopped
exit 127 — the NDK r27c tree is gone
from this VM (disk cleanup; no
download taken, source-only). This
step touches no native code, so the
stages covering it passed; the
native check is owed once an NDK
stands again. UNVERIFIED-ON-DEVICE.
