# M6 step 441 — media touch-icon announcement reported

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Steps 420–440 closed the standing
WebView/WebChromeClient defaults one by
one; grep confirmed this one still stood
open: no `onReceivedTouchIconUrl`
anywhere in code. A media page's
touch-icon announcement took the
platform default: silently dropped.
HOME/reload, Asset Blacklist and
downloads staying unsupported remain
Joe's calls, unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure model beside step 440's:
  `MediaTouchIconUrl` (REPORTED only
  for the first non-blank announcement
  a decoder makes; repeats, absent and
  blank URLs IGNORED; paused/objectMedia
  stated, changing nothing). There is
  no favicon surface in VR, and the URL
  is page content this shell will not
  retain, display, log or fetch — the
  model takes only its non-blankness,
  never the text. Status lines:
  `FACE n TOUCH ICON` /
  `PARCEL TOUCH ICON`, each with a
  ` PRECOMPOSED` suffix when the
  platform calls the icon precomposed;
  IGNORED formats as the empty string
  and is never shown.
- `AndroidMediaDecoderSource`: the
  standing `WebChromeClient` gains
  `onReceivedTouchIconUrl` (signature
  verified against the SDK android.jar:
  `onReceivedTouchIconUrl(WebView,
  String, boolean)`). It does NOT stop
  the decoder — a touch icon is
  information, not a refusal, and
  `onReceivedError` remains transport
  death. The reported flag lives on the
  per-decoder `WebStanding`, so a
  replaced decoder (an accepted
  navigation, step 418) starts fresh
  and its first announcement reports,
  while repeats on the same decoder
  stay silent. Only a current decoder's
  REPORTED announcement reports,
  through the new `onTouchIconUrl`
  callback; stale/repeat/blank silent.
  The step-421 transport gains the same
  override and ignores it whole: the
  capture stands (a touch icon is not a
  refusal, unlike steps 435–437), it is
  not reported (it would misname the
  face), and the URL is not read.
- `QuestVrActivity` wires
  `onTouchIconUrl` panel-else-touch
  exactly like `onIcon`: the controls
  panel when it shows this object (not
  error-styled), else the touch status
  line. Moves nothing, sim never told.
- Harness section 495
  (`tools/ProbeHarnessMediaTouchIcon.kt`),
  13 checks; the fixed verify.sh list
  gained the file (contents edited
  only).

## Not claimed

No WebView ran; whether Horizon OS's
WebView announces touch icons for
media pages, and how often, is a
device-run fact. Fetching or showing
the icon itself is unbuilt — it would
mean retaining and fetching a
page-supplied URL, a deliberate
decision, not a default. HOME/reload,
Asset Blacklist and downloads remain
Joe's calls.

## Landing

Step landed Dec 17, 2026: remote
3908851dd34af5cdf1bfe437c3b1486420a3d7ce,
tree 79202b58b13e30a5a6701864c48037bb093d889c
verified local = remote, sync gate OK,
422 ref-create standing, patch_ref 200,
head re-read separately. Verify: one
run passed harness all PASS (5865
total, section 495 included) and the
Android compile stage, then the native
stage stopped exit 127 — the NDK r27c
tree is gone from this VM (disk cleanup;
no download taken, source-only). This
step touches no native code, so the
stages covering it passed; the native
check is owed once an NDK stands again.
UNVERIFIED-ON-DEVICE.
