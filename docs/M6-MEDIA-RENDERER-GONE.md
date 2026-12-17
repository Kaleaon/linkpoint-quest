# M6 step 429 — media renderer death handled

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Steps 424-428 closed the window-close,
JavaScript-dialog, permission-request,
file-chooser and beforeunload members
of the silent-drop family. This one is
worse than silent: grep confirmed no
`onRenderProcessGone` anywhere in code,
so a media page whose renderer process
crashed (a heavy or hostile page) or
was killed by the system to reclaim
memory took the platform default —
returning false kills the whole app
process with the renderer. One bad
media prim could take the viewer down.
HOME/reload, Asset Blacklist and
downloads staying unsupported remain
Joe's calls, unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure model beside step 428's:
  `MediaRendererGone` (CRASHED /
  KILLED), `mediaRendererGone` (the
  platform's crash word classifies it),
  and `mediaRendererGoneStatusLine`
  (`FACE n RENDERER CRASHED` /
  `FACE n RENDERER KILLED` /
  `PARCEL RENDERER ...`; the page URL
  never rides it).
- `AndroidMediaDecoderSource`: the
  standing `WebViewClient` gains
  `onRenderProcessGone`, returning true
  (handled here — the app lives). A
  current decoder reports through the
  new `onRendererGone` callback, then
  retires through the existing `fail()`
  path: teardown destroys the dead
  WebView and `onFailure`'s bounded
  retry / retire decides what stands
  next, exactly as a main-frame load
  error already did. A stale decoder's
  WebView is destroyed and reports
  nothing. The dead WebView is never
  used again either way. The step-421
  new-window transport client gains the
  same override: its death closes the
  capture as a refusal instead of
  killing the app.
- `QuestVrActivity` wires
  `onRendererGone` to
  `onMediaRendererGone`, which reports
  on the media controls panel when it
  shows that object, else on the touch
  status line (parcel media's only
  line) — steps 420-428's reporting
  shape unchanged. The handler moves
  nothing and tells the sim nothing;
  the retry behind `onFailure` is the
  only thing that may stand a fresh
  decoder up.

## Recorded choices and gaps

- **No automatic reload beyond the
  bounded retry:** a page that crashes
  its renderer repeatedly retires
  through the same bounded path as a
  failing load; it does not get an
  unbounded respawn loop.
- Whether Horizon OS's WebView delivers
  this callback for the offscreen page
  exactly as stock Android documents
  (API 26+; minSdk is 29) is a device
  check for the first Quest run.
- `onReceivedSslError` and
  `onReceivedHttpAuthRequest` still
  take their platform defaults (cancel,
  silently) — the next members of the
  family if the loop continues there.
- HOME/reload, Asset Blacklist and
  downloads staying unsupported remain
  Joe's calls, unbuilt.

Harness section 483
(`tools/ProbeHarnessMediaRendererGone.kt`),
9 checks: classification (crashed /
killed), status lines (face crash /
face kill / parcel, no URL), platform
pins (the standing override reports,
retires through `fail()` and returns
true, never false; a stale decoder is
destroyed and reports nothing; the
transport's death closes as a refusal),
activity pins (wiring, panel-else-touch
report, handler never navigates or
controls the sim). No check claims a
WebView ran.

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
enough to crash or lose its renderer on
a real media prim) or the next M6 parity
piece; HOME/reload and Asset Blacklist
only if Joe wants.

## Landing

Step landed Dec 16, 2026: remote
438f8d0df34069f11f76d885e660b2bfcec28c34,
tree d5368ebad5df6cad160524c8caf7e4062e289a96
verified local = remote, sync gate OK,
422 ref-create standing, patch_ref 200,
head re-read separately. Verify: harness
section 483 all PASS (5726 total) and the
Android compile stage passed, then the
native stage stopped exit 127 -- the
NDK r27c tree is gone from this VM (disk
cleanup; no download taken, source-only).
This step touches no native code, so the
stages covering it passed; the native
check is owed once an NDK stands again.
UNVERIFIED-ON-DEVICE.
