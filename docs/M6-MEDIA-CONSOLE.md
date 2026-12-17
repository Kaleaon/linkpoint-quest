# M6 step 436 — media console error reported

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Steps 420-435 closed the standing
WebView/WebChromeClient defaults one by
one; grep confirmed this one still stood
open: no `onConsoleMessage` anywhere in
code (`onReceivedLoginRequest` still
stands open, untouched by this step). A
media page's console output took the
platform default: unhandled, left to the
platform's own logging of page content,
and the wearer never learned the page's
script had errored. HOME/reload, Asset
Blacklist and downloads staying
unsupported remain Joe's calls, unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure model beside step 435's:
  `MediaConsole` (REPORTED only for the
  ERROR level, matched case-insensitively
  on the level name the shell passes in
  so the model stays Android-free;
  TIP/LOG/WARNING/DEBUG and an absent
  level IGNORED — console chatter must
  not spam the status line;
  paused/objectMedia stated, changing
  nothing). Status lines:
  `FACE n CONSOLE ERROR` /
  `PARCEL CONSOLE ERROR`; IGNORED
  formats as the empty string, never
  shown. Only the level is read — the
  message text, source id and line
  number never are.
- `AndroidMediaDecoderSource`: the
  standing `WebChromeClient` gains
  `onConsoleMessage` (signature verified
  against the SDK android.jar:
  `onConsoleMessage(ConsoleMessage)`
  returning Boolean, reading only
  `messageLevel().name`; the level enum
  is TIP/LOG/WARNING/ERROR/DEBUG). It
  returns true at every level — handled
  here, so page content is never left
  to the platform's default logging —
  and does NOT stop the decoder: a
  script error does not end the page,
  and `onReceivedError` remains
  transport death. A current decoder
  with a REPORTED decision reports
  through the new `onConsoleError`
  callback; stale or IGNORED reports
  nothing. The step-421 new-window
  transport gains the same override,
  also returning true always: an ERROR
  closes the capture as a refusal, the
  same call step 435 made for a
  main-frame HTTP error (the page
  itself failing), while chatter below
  ERROR is ignored and the capture
  stands. Script is left disabled on
  the transport, so a console message
  there is expected to be rare; if it
  fires, it fires handled.
- `QuestVrActivity` wires the callback,
  reporting on the media controls panel
  when it shows that object, else on
  the touch status line (parcel media's
  only line) — steps 420-435's
  reporting shape unchanged. The
  handler moves nothing and tells the
  sim nothing.

## Recorded choices and gaps

- **ERROR only:** a WARNING is the
  page's business, not the wearer's
  status line; reporting every level
  would bury real reports under
  chatter. The pure classifier states
  the rule over exactly the inputs a
  future re-decision (say, WARNING
  too, or a repeat-error throttle)
  would have to revisit. No throttle
  stands now: a page erroring in a
  loop will re-report, and whether
  that wants damping is a device-run
  observation, not a guess made here.
- The message text, source id and line
  number are never read, shown or
  logged — page content. Only the
  level word is reported; no message
  is retained. The deprecated
  three-argument console callback,
  which would hand over the text
  itself, is not overridden.
- Whether Horizon OS's WebView delivers
  this callback for the offscreen page
  exactly as stock Android documents
  (including which script errors reach
  it) is a device check for the first
  Quest run.
- HOME/reload, Asset Blacklist and
  downloads staying unsupported remain
  Joe's calls, unbuilt.

Harness section 490
(`tools/ProbeHarnessMediaConsole.kt`),
11 checks: classifier matrix (ERROR
reported in any casing; TIP/LOG/
WARNING/DEBUG ignored; absent/empty/
unknown levels ignored; paused/kind
variants change nothing), status lines
(face / parcel / ignored-empty, no URL),
platform pins (standing client reads
only the level name, reports only
REPORTED, returns true, never reads
message/source/line, never stops the
decoder; transport ERROR closes as a
refusal and returns true; exactly two
console overrides), activity pins
(wiring, panel-else-touch report,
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
media page returning 404/500 + a media
page whose script logs a console error)
or the next M6 parity piece
(`onReceivedLoginRequest` default
remains); HOME/reload and Asset
Blacklist only if Joe wants.

## Landing

Step landed Dec 17, 2026: remote
46dda625098862a9f3b9af91a9884b41fe6b5654,
tree 3b4fd93dc820336e38eb9be6a8a07b487db0a23e
verified local = remote, sync gate OK,
422 ref-create standing, patch_ref 200,
head re-read separately. Verify: one
run passed harness all PASS (5798
total, section 490 included) and the
Android compile stage, then the native
stage stopped exit 127 -- the NDK r27c
tree is gone from this VM (disk cleanup;
no download taken, source-only). This
step touches no native code, so the
stages covering it passed; the native
check is owed once an NDK stands again.
UNVERIFIED-ON-DEVICE.
