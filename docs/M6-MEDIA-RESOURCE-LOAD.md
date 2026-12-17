# M6 step 445 — media page resource-load announcement reported

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Steps 420–444 closed the standing
WebView/WebChromeClient defaults one by
one; grep confirmed this one still stood
open: no `onLoadResource` anywhere in
app/src. The platform's word that a
media page is loading a subresource
took the default: silently dropped, so
the wearer had progress and finish but
no word that the page had begun pulling
its pieces in. HOME/reload, Asset
Blacklist and downloads staying
unsupported remain Joe's calls, unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure model beside step 444's:
  `MediaResourceLoad` (REPORTED only
  for the first non-blank announcement
  a decoder makes; repeats and blank
  announcements IGNORED;
  paused/objectMedia stated, changing
  nothing). Status lines:
  `FACE n LOADING RESOURCE` /
  `PARCEL LOADING RESOURCE`; IGNORED
  formats as the empty string and is
  never shown. First-per-decoder is
  the steps 440–443 reasoning at this
  callback's cadence: the platform
  fires once per subresource, and the
  line carries no per-resource
  content, so reporting every
  announcement would flood the status
  line with identical content-free
  lines over whatever stands there.
  Only the announcement's
  non-blankness enters the model —
  the address text is never retained,
  shown, logged or fetched. A blank
  announcement does not spend the
  first report. A replaced decoder is
  a new page and its first non-blank
  announcement reports afresh.
- `AndroidMediaDecoderSource`: the
  standing `WebViewClient` gains
  `onLoadResource` (signature verified
  against the SDK android.jar:
  `onLoadResource(WebView, String)`).
  It does NOT stop the decoder —
  loading a resource is information,
  not a refusal, and
  `onReceivedError` remains transport
  death. The reported flag lives on
  the per-decoder `WebStanding`, so a
  replaced decoder (an accepted
  navigation, step 418) starts fresh
  and its first non-blank announcement
  reports, while repeats on the same
  decoder stay silent. Only a current
  decoder's REPORTED announcement
  records the flag and reports through
  the new `onResourceLoad` callback;
  stale/repeat/blank silent. The
  step-421 transport gains the same
  override and ignores it whole: the
  capture stands (loading a resource
  is not a refusal, unlike steps
  435–437), it is not reported either
  (it would misstate the face), and
  the address is not read at all.
- `QuestVrActivity` wires
  `onResourceLoad` panel-else-touch
  exactly like `onScaleChange`: the
  controls panel when it shows this
  object (not error-styled), else the
  touch status line. Moves nothing,
  sim never told.
- Harness section 499
  (`tools/ProbeHarnessMediaResourceLoad.kt`),
  14 checks; the fixed verify.sh list
  gained the file (contents edited
  only).

## Not claimed

No WebView ran; whether Horizon OS's
WebView delivers resource-load
announcements for media pages, and at
what cadence, is a device-run fact.
Nothing here fetches, shows or counts
resources beyond the first
announcement — a per-resource list or
counter would be a separate deliberate
step, and the address text stays
unread beyond non-blankness. HOME/
reload, Asset Blacklist and downloads
remain Joe's calls.

## Landing

Step landed Dec 17, 2026: remote
8fdcc213ef991bfc3fd07db72a5565b350aacfb9,
tree ae38a1029e7578c2347e91052f4b36d81a7c5c1d
verified local = remote, sync gate OK,
422 ref-create standing, patch_ref 200,
head re-read separately. Verify: run 1
of the fixed verify.sh passed section
499's 14 checks but failed three others
— two step-443 source checks whose
spans now included this step's `url`
parameter (fixed by naming the
parameter `resource`, so the page
address still stands unread) and one
unrelated flake ("kick mid-handshake
fails the connect with the reason");
run 2 passed the harness all PASS
(5919 total, section 499 included) and
the Android compile stage, then the
native stage stopped exit 127 — the
NDK r27c tree is gone from this VM
(disk cleanup; no download taken,
source-only). This step touches no
native code, so the stages covering
it passed; the native check is owed
once an NDK stands again.
UNVERIFIED-ON-DEVICE.
