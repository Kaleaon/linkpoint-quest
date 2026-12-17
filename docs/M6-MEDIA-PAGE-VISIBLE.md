# M6 step 443 — media page first-visible-commit reported

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Steps 420–442 closed the standing
WebView/WebChromeClient defaults one by
one; grep confirmed this one still stood
open: no `onPageCommitVisible` anywhere
in app/src. The platform's word that a
navigation's content first became
visible took the default: silently
dropped, so the wearer had loading
progress (step 439) and page finish,
but never the moment anything was
actually on the face. `onLoadResource`
and `onScaleChanged` also stand open
and were deliberately not taken this
run — one default per step.
HOME/reload, Asset Blacklist and
downloads staying unsupported remain
Joe's calls, unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure model beside step 442's:
  `MediaPageCommitVisible` (REPORTED
  only for the first visible commit a
  decoder makes; repeats IGNORED;
  paused/objectMedia stated, changing
  nothing). Status lines:
  `FACE n PAGE VISIBLE` /
  `PARCEL PAGE VISIBLE`; IGNORED
  formats as the empty string and is
  never shown. First-per-decoder is
  deliberate, not a throttle: the
  platform fires once per navigation,
  but the line carries no
  per-navigation content — the page
  URL argument is never read,
  retained or logged — so a repeat
  would restate the identical line
  over whatever stands there. That is
  the same reason steps 440–442
  report first-per-decoder, while the
  title (step 438, content-bearing)
  reports every retitle. A replaced
  decoder is a new page and reports
  afresh.
- `AndroidMediaDecoderSource`: the
  standing `WebViewClient` gains
  `onPageCommitVisible` (signature
  verified against the SDK
  android.jar:
  `onPageCommitVisible(WebView,
  String)`). The URL argument is not
  read — the harness pins that the
  override body never names it — so
  no page address enters the model,
  a status line or a log. It does
  NOT stop the decoder either —
  becoming visible is information,
  not a refusal, and
  `onReceivedError` remains transport
  death. The reported flag lives on
  the per-decoder `WebStanding`, so a
  replaced decoder (an accepted
  navigation, step 418) starts fresh
  and its first commit reports, while
  repeats on the same decoder stay
  silent. Only a current decoder's
  REPORTED commit reports, through
  the new `onPageVisible` callback;
  stale/repeat silent. The step-421
  transport gains the same override
  and ignores it whole: the capture
  stands (becoming visible is not a
  refusal, unlike steps 435–437), it
  is not reported (it would misname
  the face), and its URL argument is
  not read either.
- `QuestVrActivity` wires
  `onPageVisible` panel-else-touch
  exactly like `onFocusRequest`: the
  controls panel when it shows this
  object (not error-styled), else the
  touch status line. Moves nothing,
  sim never told.
- Harness section 497
  (`tools/ProbeHarnessMediaPageVisible.kt`),
  12 checks; the fixed verify.sh list
  gained the file (contents edited
  only).

## Not claimed

No WebView ran; whether Horizon OS's
WebView delivers first-visible commits
for media pages, and exactly when
relative to progress/finish, is a
device-run fact. Nothing here arms
capture earlier or changes what the
face shows — the commit is reported,
not acted on; using it to gate capture
would be a separate deliberate step.
`onLoadResource` and `onScaleChanged`
remain open defaults for later steps.
HOME/reload, Asset Blacklist and
downloads remain Joe's calls.

## Landing

Step landed Dec 17, 2026: remote
1c005916f7a9ce0b0be4829a7786fd17e1ef2128,
tree 2d236567bb9e6a6944b37f9e3ffd3c52505eff40
verified local = remote, sync gate OK,
422 ref-create standing, patch_ref 200,
head re-read separately. Verify: two
runs of the fixed verify.sh; section
497's 12 checks passed in both, and
each run's sole failure was a
different unrelated caps-timing load
flake (run 1: texture fetcher over
GetTexture; run 2: GetMesh fallback
when GetMesh2 is absent) — 5888 of
5889 checks passing each time. The
harness failure stops the script
before the Android compile and native
stages, so neither is claimed this
step; the override signature was
verified against the SDK android.jar
instead. UNVERIFIED-ON-DEVICE.
