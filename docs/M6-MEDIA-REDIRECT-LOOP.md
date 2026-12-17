# M6 step 434 — media redirect loop refused

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Steps 420-433 closed the standing
WebView/WebChromeClient defaults one by
one; grep confirmed this one still stood
open: no `onTooManyRedirects` anywhere in
code (`onJsPrompt` already stands from
step 425, completing the JS dialog trio).
A media page bouncing through redirects
past the platform limit took the platform
default: the load cancelled with no
report — the wearer saw a face that
simply never arrived and never learned a
redirect loop was the reason. HOME/reload,
Asset Blacklist and downloads staying
unsupported remain Joe's calls, unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure model beside step 433's:
  `MediaRedirectLoop` (REFUSED, always —
  a loop that has already burned the
  platform's redirect budget does not get
  more). Status lines: `FACE n REDIRECT
  LOOP REFUSED` / `PARCEL REDIRECT LOOP
  REFUSED`; the URL never rides them.
- `AndroidMediaDecoderSource`: the
  standing `WebViewClient` gains
  `onTooManyRedirects` — the cancel
  message is sent first (signature
  verified against the SDK android.jar:
  `onTooManyRedirects(WebView, Message,
  Message)`, cancel then continue) and
  the continue message is never sent
  anywhere in the file. A current decoder
  reports through the new `onRedirectLoop`
  callback; a stale decoder's loop is
  still cancelled but reports nothing.
  The step-421 new-window transport gains
  the same override: cancel, and the
  capture closes as a refusal.
- `QuestVrActivity` wires the callback,
  reporting on the media controls panel
  when it shows that object, else on the
  touch status line (parcel media's only
  line) — steps 420-433's reporting shape
  unchanged. The handler moves nothing
  and tells the sim nothing.

## Recorded choices and gaps

- **No continue surface, by default:**
  the refusal is hard. A keep-redirecting
  surface (or a higher redirect budget)
  for a media prim is Joe's call, unbuilt;
  the pure classifier states the rule over
  exactly the inputs such a surface would
  have to re-decide.
- The URL is never read, shown or logged
  — page content. Only the fact of the
  loop is reported; no redirect chain is
  retained.
- Whether Horizon OS's WebView delivers
  this callback for the offscreen page
  exactly as stock Android documents
  (including its redirect budget) is a
  device check for the first Quest run.
- HOME/reload, Asset Blacklist and
  downloads staying unsupported remain
  Joe's calls, unbuilt.

Harness section 488
(`tools/ProbeHarnessMediaRedirectLoop.kt`),
10 checks: refusal over every input,
status lines (face / parcel, no URL),
platform pins (standing client cancels
and reports, stale cancel lands before
the report gate, continue message never
sent anywhere, transport cancels and
closes as a refusal, exactly two redirect
overrides), activity pins (wiring,
panel-else-touch report, handler never
navigates or controls the sim). No check
claims a WebView ran.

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
redirect-loops on a real media prim) or
the next M6 parity piece
(`onReceivedHttpError` /
`onReceivedLoginRequest` /
`onConsoleMessage` defaults remain);
HOME/reload and Asset Blacklist only if
Joe wants.

## Landing

Step landed Dec 17, 2026: remote
449bd4080617e4c2567491bb9e20980b2026f860,
tree 1d705c338c25ae37106fe7c1fb1aaaaa72e875a5
verified local = remote, sync gate OK,
422 ref-create standing, patch_ref 200,
head re-read separately. Verify: one run
passed harness all PASS (5776 total,
section 488 included) and the Android
compile stage, then the native stage
stopped exit 127 -- the NDK r27c tree is
gone from this VM (disk cleanup; no
download taken, source-only). This step
touches no native code, so the stages
covering it passed; the native check is
owed once an NDK stands again.
UNVERIFIED-ON-DEVICE.
