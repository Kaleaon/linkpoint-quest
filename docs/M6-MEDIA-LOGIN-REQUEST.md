# M6 step 437 — media login request refused

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Steps 420-436 closed the standing
WebView/WebChromeClient defaults one by
one; grep confirmed this one still stood
open: no `onReceivedLoginRequest`
anywhere in code. A media page asking
the platform to log it in automatically
took the platform default, which may try
an auto-login through the device account
store when an account is named — a
credential act on a media-prim page's
say-so, with no report to the wearer.
HOME/reload, Asset Blacklist and
downloads staying unsupported remain
Joe's calls, unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure model beside step 436's:
  `MediaLoginRequest` (REFUSED always —
  no auto-login is attempted and no
  credential is supplied;
  paused/objectMedia stated, changing
  nothing). Status lines:
  `FACE n LOGIN REFUSED` /
  `PARCEL LOGIN REFUSED`. The realm,
  account and args are page / server
  content and are never read, shown or
  logged.
- `AndroidMediaDecoderSource`: the
  standing `WebViewClient` gains
  `onReceivedLoginRequest` (signature
  verified against the SDK android.jar:
  `onReceivedLoginRequest(WebView,
  String, String, String)`). It does
  nothing that logs in — the account
  store is never touched and no
  credential is supplied — and does NOT
  stop the decoder: the page continues
  unauthenticated, as it stands, and
  `onReceivedError` remains transport
  death. A current decoder reports
  through the new `onLoginRequest`
  callback; a stale decoder reports
  nothing (its request is refused the
  same way). The step-421 new-window
  transport gains the same override: the
  request closes the capture as a
  refusal, the same call step 435 made
  for a main-frame HTTP error and step
  436 for a console ERROR (the page
  itself failing to stand as asked).
- `QuestVrActivity` wires the callback,
  reporting on the media controls panel
  when it shows that object, else on
  the touch status line (parcel media's
  only line) — steps 420-436's
  reporting shape unchanged. The
  handler moves nothing and tells the
  sim nothing.

## Recorded choices and gaps

- **Refuse, never auto-login:** a media
  prim's page has no claim on the
  wearer's device accounts. There is no
  login surface on the face; inventing
  one (account picker, credential entry)
  is Joe's call, unbuilt. Until then the
  honest answer is a refusal, reported,
  with the page left standing
  unauthenticated — the same shape as
  the HTTP-auth (step 430) and
  client-certificate (step 431)
  refusals, except nothing here needs
  cancelling: not acting is the refusal.
- The realm, account and args are never
  read beyond the override's own
  parameter names, never shown and never
  logged — page / server content. Only
  the refusal word is reported; nothing
  about the request is retained.
- Whether Horizon OS's WebView delivers
  this callback for the offscreen page
  exactly as stock Android documents
  (including which pages trigger it) is
  a device check for the first Quest
  run.
- HOME/reload, Asset Blacklist and
  downloads staying unsupported remain
  Joe's calls, unbuilt.

Harness section 491
(`tools/ProbeHarnessMediaLoginRequest.kt`),
11 checks: classifier (always REFUSED;
paused/kind variants change nothing),
status lines (face / parcel, no realm,
account or URL), platform pins
(standing client reports current only,
reads none of realm/account/args, never
stops or captures the decoder;
transport closes as a refusal; exactly
two login overrides; no account-store
or credential path anywhere in the
platform file), activity pins (wiring,
panel-else-touch report, handler never
navigates or controls the sim). No
check claims a WebView ran.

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
media page returning 404/500 + a media
page whose script logs a console error +
a media page that asks for an automatic
login) or the next M6 parity piece;
HOME/reload and Asset Blacklist only if
Joe wants.

## Landing

Step landed Dec 17, 2026: remote
1d10fa1a20188a056c5029116e52134685316da1,
tree a7683a741e0bf551a9a45a3b1ade48d77dd79bd6
verified local = remote, sync gate OK,
422 ref-create standing, patch_ref 200,
head re-read separately. Verify: one
run passed harness all PASS (5809
total, section 491 included) and the
Android compile stage, then the native
stage stopped exit 127 -- the NDK r27c
tree is gone from this VM (disk cleanup;
no download taken, source-only). This
step touches no native code, so the
stages covering it passed; the native
check is owed once an NDK stands again.
UNVERIFIED-ON-DEVICE.
