# M6 step 450 — media page default video poster requested, reported

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Steps 420–449 closed the standing
WebView/WebChromeClient defaults one by
one; the remaining open defaults decide
or supply things. Grep confirmed this
one still stood open: no
`getDefaultVideoPoster` anywhere in
app/src. When a page's video had no
poster of its own, the platform asked
for a default one and took the default
answer silently: none supplied, and the
wearer had no word back. Earlier steps
set this getter aside as one that
supplies a poster; this step takes it
without supplying anything new — the
override reports and returns null,
exactly the platform default, so what
the page shows does not change.
Supplying a poster would be a separate
deliberate step. The remaining open
defaults still decide or supply things
(`shouldInterceptRequest` decides what
the page gets, `onJsTimeout` decides
whether script continues, the
`getVideoLoadingProgressView` /
`getVisitedHistory` getters supply a
view or the visited history), and
`onGeolocationPermissionsHidePrompt`
stays not taken (step 442). HOME/reload,
Asset Blacklist and downloads staying
unsupported remain Joe's calls, unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure model beside step 449's:
  `MediaVideoPoster` (REPORTED only for
  the first ask a decoder makes; repeats
  IGNORED; paused/objectMedia stated,
  changing nothing). There is no absent
  case — the getter takes no argument,
  so every ask is an ask. Status lines:
  `FACE n NO POSTER` / `PARCEL NO
  POSTER`; IGNORED formats as the empty
  string and is never shown.
  First-per-decoder is the steps 440–443
  and 445–449 reasoning at this getter's
  cadence: the platform may ask once per
  video element, and the line carries no
  per-video content, so reporting every
  one would restate the identical
  content-free line over whatever stands
  there. Nothing about the video enters
  the model — the getter takes no
  argument — and nothing is retained,
  shown or logged. A replaced decoder is
  a new page and reports afresh.
- `AndroidMediaDecoderSource`: the
  standing `WebChromeClient` gains
  `getDefaultVideoPoster` (signature
  verified against the SDK android.jar:
  `Bitmap getDefaultVideoPoster()`, no
  arguments; the Kotlin override returns
  `Bitmap?`, `Bitmap` already imported;
  placed after step 449's
  `onExceededDatabaseQuota` at the end
  of the standing chrome client, so
  earlier harness source spans that now
  include this override still hold). It
  returns null — the platform default —
  so no poster is supplied. It does NOT
  stop the decoder either: a missing
  poster is information, not a refusal,
  and `onReceivedError` remains
  transport death. The reported flag
  lives on the per-decoder
  `WebStanding`, so a replaced decoder
  (an accepted navigation, step 418)
  starts fresh and its first ask
  reports, while repeats on the same
  decoder stay silent. Only a current
  decoder's REPORTED ask records the
  flag and reports through the new
  `onVideoPoster` callback; stale/repeat
  silent (a stale decoder still gets the
  same null answer). The step-418
  transport's chrome client gains the
  same override and answers null without
  reporting: the capture stands (a
  missing poster is not a refusal,
  unlike steps 435–437), it is not
  reported either (it would misstate the
  face), and nothing is read at all.
- `QuestVrActivity` wires
  `onVideoPoster` panel-else-touch
  exactly like `onQuotaExceeded`: the
  controls panel when it shows this
  object (not error-styled), else the
  touch status line. Moves nothing, sim
  never told.
- Harness section 504
  (`tools/ProbeHarnessMediaVideoPoster.kt`),
  12 checks; the fixed verify.sh list
  gained the file (contents edited
  only).

## Not claimed

No WebView ran; whether Horizon OS's
WebView asks for a default poster for
media pages, and at what cadence, is a
device-run fact. Nothing here supplies,
draws or otherwise acts on a poster —
it is reported, and the default answer
stands; supplying one would be a
separate deliberate step.
HOME/reload, Asset Blacklist and
downloads remain Joe's calls.

## Landing

Step landed Dec 17, 2026: remote
ade031fda720794ab451e18a14f322d5e7c9a624,
tree ecab28b184e92b44bfa119e2870e0e1275220de3
verified local = remote, sync gate OK,
422 ref-create standing, patch_ref 200,
head re-read separately. Verify: one
run of the fixed verify.sh passed the
harness all PASS (5988 total, section
504's 12 checks included) and the
Android compile stage, then the native
stage stopped exit 127 — the NDK r27c
tree is gone from this VM (disk cleanup;
no download taken, source-only). This
step touches no native code, so the
stages covering it passed; the native
check is owed once an NDK stands again.
UNVERIFIED-ON-DEVICE.
