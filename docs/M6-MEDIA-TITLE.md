# M6 step 438 — media page title reported

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Steps 420-437 closed the standing
WebView/WebChromeClient defaults one by
one; grep confirmed this one still stood
open: no `onReceivedTitle` (nor
`onProgressChanged` / `onReceivedIcon`)
anywhere in code. The title a media
page announced took the platform
default: silently dropped, so the
wearer was never told what page the
face stands on. HOME/reload, Asset
Blacklist and downloads staying
unsupported remain Joe's calls, unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure model beside step 437's:
  `MediaTitle` (REPORTED only for a
  title still non-blank after
  sanitising; blank, whitespace-only,
  control-only and absent titles
  IGNORED; paused/objectMedia stated,
  changing nothing). `mediaTitleText`
  sanitises for the status line:
  control characters and whitespace
  runs collapse to single spaces, the
  ends trim, and anything past 48
  chars is cut with an ellipsis marker
  inside the cap (never splitting a
  surrogate pair). Status lines:
  `FACE n TITLE <sanitised>` /
  `PARCEL TITLE <sanitised>`; IGNORED
  formats as the empty string and is
  never shown.
- `AndroidMediaDecoderSource`: the
  standing `WebChromeClient` gains
  `onReceivedTitle` (signature verified
  against the SDK android.jar:
  `onReceivedTitle(WebView, String)`).
  It does NOT stop the decoder — a
  title is information, not a refusal,
  and `onReceivedError` remains
  transport death. A current decoder
  with a REPORTED title reports the
  sanitised text through the new
  `onTitle` callback; a stale decoder,
  and a blank title, report nothing.
  The step-421 new-window transport
  gains the same override and ignores
  it whole: a title is not a refusal,
  so unlike steps 435-437 the capture
  stands, and it is not reported
  either — the transport is a throwaway
  candidate capture, not the standing
  page, so its title would misname the
  face. The transport's title text is
  not read.
- `QuestVrActivity` wires the callback,
  reporting on the media controls panel
  when it shows that object, else on
  the touch status line (parcel media's
  only line) — steps 420-437's
  reporting shape unchanged, except the
  panel line is not error-styled: a
  title is information. The handler
  moves nothing and tells the sim
  nothing.

## Recorded choices and gaps

- **Title is page content, wearer-only:**
  unlike the realm/account/args of
  step 437 or the console text of step
  436, the title's whole point is to
  be read by the wearer, so the
  sanitised text rides their own status
  line — and nowhere else. It is never
  logged, never reported to the grid,
  never sent to the sim, and retained
  nowhere past that line. Sanitising
  (collapse, trim, 48-char cap) keeps
  one page from flooding the line or
  breaking its shape with newlines or
  control characters.
- **Blank titles stay silent:** a page
  announcing no title names nothing;
  an empty report would only spam the
  line and could overwrite a refusal
  the wearer still needs. The same
  call step 436 made for console
  chatter below ERROR.
- **No throttle stands:** a page that
  retitles itself in a loop would
  repaint the status line each time.
  Damping is a device-run call, the
  same recorded gap as step 436's
  repeat-error throttle; nothing here
  invents a rate.
- Whether Horizon OS's WebView delivers
  this callback for the offscreen page
  exactly as stock Android documents
  (including on title changes after
  load) is a device check for the
  first Quest run.
- HOME/reload, Asset Blacklist and
  downloads staying unsupported remain
  Joe's calls, unbuilt.

Harness section 492
(`tools/ProbeHarnessMediaTitle.kt`),
15 checks: classifier (non-blank
REPORTED both kinds; paused/kind
change nothing; blank/absent/
whitespace/control-only IGNORED),
sanitising (collapse + trim, 48-char
cap with ellipsis, exact-cap
unchanged, surrogate pair never
split), status lines (face / parcel,
IGNORED and blank empty, raw control
characters never ride the line),
platform pins (standing reports
current + REPORTED only with the
sanitised text, never stops or
captures the decoder; transport
ignores the title and its capture
stands; exactly two title overrides),
activity pins (wiring, panel-else-
touch report, not error-styled,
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
page whose script logs a console error +
a media page that asks for an automatic
login + a media page with a title, and
one that retitles itself) or the next
M6 parity piece; HOME/reload and Asset
Blacklist only if Joe wants.

## Landing

Step landed Dec 17, 2026: remote
58e092840ad94672e235e6066c215f559c814203,
tree 6f0688e0a6337222dbc600c7e774de4b6cfc6cbb
verified local = remote, sync gate OK,
422 ref-create standing, patch_ref 200,
head re-read separately. Verify: one
run passed harness all PASS (5824
total, section 492 included) and the
Android compile stage, then the native
stage stopped exit 127 -- the NDK r27c
tree is gone from this VM (disk cleanup;
no download taken, source-only). This
step touches no native code, so the
stages covering it passed; the native
check is owed once an NDK stands again.
UNVERIFIED-ON-DEVICE.
