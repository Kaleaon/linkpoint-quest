# M6 step 433 — media fullscreen refused

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Steps 420-432 closed the standing
WebView/WebChromeClient defaults one by
one; grep confirmed this one still stood
open: no `onShowCustomView` and no
`onHideCustomView` anywhere in code. A
media page calling `requestFullscreen`
(or a video going fullscreen) took the
platform default with no report — the
wearer saw the face not change and never
learned fullscreen was the reason.
HOME/reload, Asset Blacklist and
downloads staying unsupported remain
Joe's calls, unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure model beside step 432's:
  `MediaFullscreen` (REFUSED, always —
  the prim face IS the surface, there is
  no window to hand a custom view to).
  Status lines: `FACE n FULLSCREEN
  REFUSED` / `PARCEL FULLSCREEN
  REFUSED`; the URL never rides them.
- `AndroidMediaDecoderSource`: the
  standing `WebChromeClient` gains
  `onShowCustomView` — the callback's
  `onCustomViewHidden()` is invoked
  first (the platform's refusal signal,
  verified against the SDK android.jar:
  both `onShowCustomView` overloads and
  `CustomViewCallback.onCustomViewHidden`
  stand as documented) and the custom
  view is never retained or shown
  (`addView` nowhere in the file). The
  orientation overload delegates to the
  plain one so the refusal and report
  happen exactly once either way the
  platform calls in. A current decoder
  reports through the new `onFullscreen`
  callback; a stale decoder's ask is
  still refused but reports nothing.
  `onHideCustomView` is a no-op:
  nothing was ever shown or retained,
  so there is nothing to remove and no
  second report. The step-421 new-window
  transport gains a chrome client with
  the same overrides: refuse, and the
  capture closes as a refusal; its hide
  ask is likewise a no-op.
- `QuestVrActivity` wires the callback,
  reporting on the media controls panel
  when it shows that object, else on the
  touch status line (parcel media's only
  line) — steps 420-432's reporting
  shape unchanged. The handler moves
  nothing and tells the sim nothing.

## Recorded choices and gaps

- **No fullscreen surface, by default:**
  the refusal is hard. A real fullscreen
  surface for a media prim (a bigger
  quad, a head-locked panel) is Joe's
  call, unbuilt; the pure classifier
  states the rule over exactly the
  inputs such a surface would have to
  re-decide.
- The URL is never read, shown or
  logged — page content. The custom
  view itself is never retained, so
  nothing of the page's fullscreen
  content outlives the ask.
- Whether Horizon OS's WebView delivers
  these callbacks for the offscreen page
  exactly as stock Android documents
  (including which overload it calls) is
  a device check for the first Quest
  run.
- HOME/reload, Asset Blacklist and
  downloads staying unsupported remain
  Joe's calls, unbuilt.

Harness section 487
(`tools/ProbeHarnessMediaFullscreen.kt`),
10 checks: refusal over every input,
status lines (face / parcel, no URL),
platform pins (standing client refuses
and reports, `addView` nowhere in the
file, stale still refused before the
report gate, orientation overload
delegates with exactly one report, hide
is a no-op, transport refuses and closes
as a refusal), activity pins (wiring,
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
calls `requestFullscreen` on a real
media prim) or the next M6 parity piece;
HOME/reload and Asset Blacklist only if
Joe wants.

## Landing

Step landed Dec 17, 2026: remote
d157b5647e9b0fb19c699440500713e248a3d91f,
tree 26cd358ce20448561b2db439e1000e884453546b
verified local = remote, sync gate OK,
422 ref-create standing, patch_ref 200,
head re-read separately. Verify: first
run caught this step's own harness
anchor (the transport chrome client
carries the same override names earlier
in the standing client body; the checks
now anchor past onJsBeforeUnload), the
second run's only failure was one
unrelated timing flake (connect falls
back to GetMesh when GetMesh2 is
absent), and the re-run passed harness
all PASS (5766 total, section 487
included) and the Android compile
stage, then the native stage stopped
exit 127 -- the NDK r27c tree is gone
from this VM (disk cleanup; no download
taken, source-only). This step touches
no native code, so the stages covering
it passed; the native check is owed
once an NDK stands again.
UNVERIFIED-ON-DEVICE.
