# M6 step 440 — media page icon reported by dimensions

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Steps 420–439 closed the standing
WebView/WebChromeClient defaults one by
one; grep confirmed this one still stood
open: no `onReceivedIcon` anywhere in
code. A media page's icon took the
platform default: silently dropped.
`onReceivedTouchIconUrl` also stands
open and is the next candidate.
HOME/reload, Asset Blacklist and
downloads staying unsupported remain
Joe's calls, unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure model beside step 439's:
  `MediaIcon` (REPORTED only for the
  first icon a decoder announces with
  both dimensions positive; repeats,
  absent and degenerate icons IGNORED;
  paused/objectMedia stated, changing
  nothing). There is no favicon surface
  in VR to show the bitmap on, and it
  is page content this shell will not
  retain, display or log — so only its
  dimensions are ever read. Status
  lines: `FACE n ICON <w>x<h>` /
  `PARCEL ICON <w>x<h>`; IGNORED (and
  degenerate dimensions) formats as
  the empty string and is never shown.
- `AndroidMediaDecoderSource`: the
  standing `WebChromeClient` gains
  `onReceivedIcon` (signature verified
  against the SDK android.jar:
  `onReceivedIcon(WebView, Bitmap)`).
  It does NOT stop the decoder — an
  icon is information, not a refusal,
  and `onReceivedError` remains
  transport death. The reported flag
  lives on the per-decoder
  `WebStanding`, so a replaced decoder
  (an accepted navigation, step 418)
  starts fresh and its first icon
  reports, while repeats on the same
  decoder stay silent. Only a current
  decoder's REPORTED icon reports,
  through the new `onIcon` callback;
  stale/repeat/degenerate silent. The
  step-421 transport gains the same
  override and ignores it whole: the
  capture stands (an icon is not a
  refusal, unlike steps 435–437), it
  is not reported (it would misname
  the face), and the bitmap is not
  read.
- `QuestVrActivity` wires `onIcon`
  panel-else-touch exactly like
  `onProgress`: the controls panel
  when it shows this object (not
  error-styled), else the touch status
  line. Moves nothing, sim never told.
- Harness section 494
  (`tools/ProbeHarnessMediaIcon.kt`),
  13 checks; the fixed verify.sh list
  gained the file (contents edited
  only).

## Not claimed

No WebView ran; whether Horizon OS's
WebView announces icons for media
pages, and how often, is a device-run
fact. Showing the icon itself (a
favicon surface on the controls panel)
is unbuilt — it would mean retaining
page-content bitmaps, a deliberate
decision, not a default. HOME/reload,
Asset Blacklist and downloads remain
Joe's calls.

## Landing

Step landed Dec 17, 2026: remote
707c95afbb9a13fe814a3734ea16ea8e6c41d713,
tree 04f7bca8b268d092c7381272a7392da7b0084999
verified local = remote, sync gate OK,
422 ref-create standing, patch_ref 200,
head re-read separately. Verify: one
run passed harness all PASS (5852
total, section 494 included) and the
Android compile stage, then the native
stage stopped exit 127 — the NDK r27c
tree is gone from this VM (disk cleanup;
no download taken, source-only). This
step touches no native code, so the
stages covering it passed; the native
check is owed once an NDK stands again.
UNVERIFIED-ON-DEVICE.
