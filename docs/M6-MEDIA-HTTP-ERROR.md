# M6 step 435 — media HTTP error reported

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Steps 420-434 closed the standing
WebView/WebChromeClient defaults one by
one; grep confirmed this one still stood
open: no `onReceivedHttpError` anywhere
in code (`onReceivedError` already stands
for transport death, main frame only).
A media page answering 404/500 took the
platform default: the error body
rendered (or not) with no report — the
wearer saw whatever the server sent and
never learned the page itself had been
refused. HOME/reload, Asset Blacklist
and downloads staying unsupported remain
Joe's calls, unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure model beside step 434's:
  `MediaHttpError` (REPORTED only for a
  main-frame status in 400..599;
  subresource errors and non-error
  codes IGNORED — the page may still
  render around a subresource miss,
  the same rule `onReceivedError`
  already follows; paused/objectMedia
  stated, changing nothing). Status
  lines: `FACE n HTTP <code>` /
  `PARCEL HTTP <code>`; IGNORED
  formats as the empty string, never
  shown. Only the numeric status code
  is read — URL, reason phrase,
  headers and body never are.
- `AndroidMediaDecoderSource`: the
  standing `WebViewClient` gains
  `onReceivedHttpError` (signature
  verified against the SDK android.jar:
  `onReceivedHttpError(WebView,
  WebResourceRequest,
  WebResourceResponse)`, reading only
  `request.isForMainFrame` and
  `errorResponse.statusCode`). It does
  NOT stop the decoder — the error
  body renders as the platform gives
  it, and `onReceivedError` remains
  transport death. A current decoder
  with a REPORTED decision reports
  through the new `onHttpError`
  callback; stale or IGNORED reports
  nothing. The step-421 new-window
  transport gains the same override:
  a main-frame HTTP error closes the
  capture as a refusal, a subresource
  miss is ignored.
- `QuestVrActivity` wires the callback,
  reporting on the media controls panel
  when it shows that object, else on
  the touch status line (parcel media's
  only line) — steps 420-434's
  reporting shape unchanged. The
  handler moves nothing and tells the
  sim nothing.

## Recorded choices and gaps

- **Error-page rendering unchanged:**
  this step reports; it does not
  replace what the face shows. A
  custom error surface (viewer-drawn
  404/500 page, retry affordance) is
  Joe's call, unbuilt; the pure
  classifier states the rule over
  exactly the inputs such a surface
  would have to re-decide.
- The URL, reason phrase, headers and
  body are never read, shown or logged
  — page content. Only the numeric
  status code is reported; no response
  is retained.
- Whether Horizon OS's WebView delivers
  this callback for the offscreen page
  exactly as stock Android documents
  (including which statuses it fires
  for) is a device check for the first
  Quest run.
- HOME/reload, Asset Blacklist and
  downloads staying unsupported remain
  Joe's calls, unbuilt.

Harness section 489
(`tools/ProbeHarnessMediaHttpError.kt`),
11 checks: classifier matrix (404/500
and the 400/599 bounds main-frame
reported; subresource ignored;
200/302/399/600 main-frame ignored;
paused/kind variants change nothing),
status lines (face / parcel /
ignored-empty, no URL), platform pins
(standing client reads main-frame word
and status code, reports only REPORTED,
never stops the decoder, transport
main-frame closes as a refusal, exactly
two HTTP-error overrides), activity
pins (wiring, panel-else-touch report,
handler never navigates or controls
the sim). No check claims a WebView
ran.

## Next

First Quest run (media draw/touch/drag/
type/ENTER + controls panel + link click
+ seek + download click + `_blank` link
+ BACK/FWD + a plain link to a download
+ a page that calls `window.close()` +
a page that calls `alert()`/`confirm()` +
a page that asks for camera/microphone/
geolocation + a page with a file input +
a page with a beforeunload handler
navigated away from + a page heavy
enough to crash or lose its renderer +
a page with a bad TLS certificate + a
page behind HTTP auth + a page whose
server asks for a client certificate + a
POST form navigated back to + a Safe
Browsing-flagged page + a page that
calls `requestFullscreen` + a page that
redirect-loops on a real media prim + a
media page returning 404/500) or the
next M6 parity piece
(`onReceivedLoginRequest` /
`onConsoleMessage` defaults remain);
HOME/reload and Asset Blacklist only if
Joe wants.

## Landing

Step landed Dec 17, 2026: remote
aab50db14d9d4b66f6cdcaad56d57995334d504b,
tree f78ea3db2569e63c88bbe6e04514a6ee0dc0db85
verified local = remote, sync gate OK,
422 ref-create standing, patch_ref 200,
head re-read separately. Verify: first
run was cut by SIGTERM during the
Android compile stage after the harness
passed (section 489 included); the
re-run passed harness all PASS (5787
total, section 489 included) and the
Android compile stage, then the native
stage stopped exit 127 -- the NDK r27c
tree is gone from this VM (disk cleanup;
no download taken, source-only). This
step touches no native code, so the
stages covering it passed; the native
check is owed once an NDK stands again.
UNVERIFIED-ON-DEVICE.
