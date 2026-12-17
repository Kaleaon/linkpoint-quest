# M6 step 442 — media page focus request reported

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Steps 420–441 closed the standing
WebView/WebChromeClient defaults one by
one; grep confirmed this one still stood
open: no `onRequestFocus` anywhere in
code. A media page asking for focus
(autofocus, a script call) took the
platform default: silently dropped.
`onGeolocationPermissionsHidePrompt`
was deliberately not taken: the show
prompt is refused instantly (step 426),
so no prompt is ever shown for a hide
to dismiss — an override there would
report an event that cannot happen.
HOME/reload, Asset Blacklist and
downloads staying unsupported remain
Joe's calls, unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure model beside step 441's:
  `MediaFocusRequest` (REPORTED only
  for the first request a decoder
  makes; repeats IGNORED;
  paused/objectMedia stated, changing
  nothing). Status lines:
  `FACE n FOCUS REQUESTED` /
  `PARCEL FOCUS REQUESTED`; IGNORED
  formats as the empty string and is
  never shown. The line says
  requested, never granted, because
  focus is not granted.
- `AndroidMediaDecoderSource`: the
  standing `WebChromeClient` gains
  `onRequestFocus` (signature verified
  against the SDK android.jar:
  `onRequestFocus(WebView)`). It does
  NOT grant focus — no `requestFocus`
  call answers the page: the VR face
  has no focus surface to hand over,
  and granting it is a deliberate
  future decision, not a default. (The
  wearer-click path's existing focus
  of the WebView for keyboard entry is
  untouched; that is the wearer
  acting, not the page.) It does NOT
  stop the decoder either — asking is
  information, not a refusal, and
  `onReceivedError` remains transport
  death. The reported flag lives on
  the per-decoder `WebStanding`, so a
  replaced decoder (an accepted
  navigation, step 418) starts fresh
  and its first request reports, while
  repeats on the same decoder stay
  silent. Only a current decoder's
  REPORTED request reports, through
  the new `onFocusRequest` callback;
  stale/repeat silent. The step-421
  transport gains the same override
  and ignores it whole: the capture
  stands (asking is not a refusal,
  unlike steps 435–437), it is not
  reported (it would misname the
  face), and focus is not granted.
- `QuestVrActivity` wires
  `onFocusRequest` panel-else-touch
  exactly like `onTouchIconUrl`: the
  controls panel when it shows this
  object (not error-styled), else the
  touch status line. Moves nothing,
  sim never told.
- Harness section 496
  (`tools/ProbeHarnessMediaFocusRequest.kt`),
  12 checks; the fixed verify.sh list
  gained the file (contents edited
  only).

## Not claimed

No WebView ran; whether Horizon OS's
WebView delivers focus requests for
media pages, and how often, is a
device-run fact. Granting focus to a
page that asks is unbuilt — it would
mean deciding what focus means on a
VR face, a deliberate decision, not a
default. HOME/reload, Asset Blacklist
and downloads remain Joe's calls.

## Landing

Step landed Dec 17, 2026: remote
7eac1553ff9087b865e0fddd3d813a911102deb0,
tree 2e327bb8796fb2b6081f3b7be23b9ed734ce4561
verified local = remote, sync gate OK,
422 ref-create standing, patch_ref 200,
head re-read separately. Verify: one
run passed harness all PASS (5877
total, section 496 included) and the
Android compile stage, then the native
stage stopped exit 127 — the NDK r27c
tree is gone from this VM (disk cleanup;
no download taken, source-only). This
step touches no native code, so the
stages covering it passed; the native
check is owed once an NDK stands again.
UNVERIFIED-ON-DEVICE.
