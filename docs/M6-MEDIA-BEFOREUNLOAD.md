# M6 step 428 — media beforeunload refused

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Steps 425-427 closed the JavaScript
dialog, permission-request and
file-chooser members of the silent-drop
family and each recorded this one:
`beforeunload` still took the platform
default. Grep confirmed it at step 428:
no `onJsBeforeUnload` anywhere in code
(only the gap notes in the step
425/426/427 docs). Android's documented
default shows its own dialog, or the
script stays suspended behind the
offscreen WebView, when a page that set
a beforeunload handler is navigated or
unloaded — either way the page could
block a navigation the wearer ordered,
and the wearer was never told the page
had tried. HOME/reload, Asset Blacklist
and downloads staying unsupported remain
Joe's calls, unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure decision model beside step 427's:
  `MediaBeforeUnload` (REFUSED — the only
  answer this shell gives),
  `mediaBeforeUnload` (object and parcel
  alike, paused or playing: no input
  lets the page hold the wearer, and the
  parameters stand so the rule is stated
  and tested over exactly the inputs a
  future stay/leave surface would have
  to re-decide), and
  `mediaBeforeUnloadStatusLine`
  (`FACE n BEFOREUNLOAD REFUSED` /
  `PARCEL BEFOREUNLOAD REFUSED`; neither
  the page URL nor the handler's message
  rides it).
- `AndroidMediaDecoderSource`: the
  standing chrome client (steps
  421/424/425/426/427) gains
  `onJsBeforeUnload`, confirming the
  `JsResult` at once — the unload /
  navigation proceeds — returning true
  (handled here, never the platform
  dialog), and a current decoder reports
  through the new `onBeforeUnload`
  callback. A stale decoder's guard is
  still confirmed, so its script does
  not stay suspended, but reports
  nothing. The URL and message are never
  read; the sim is never told.
- `QuestVrActivity` wires
  `onBeforeUnload` to
  `onMediaBeforeUnload`, which reports on
  the media controls panel when it shows
  that object, else on the touch status
  line (parcel media's only line) —
  steps 420/421/424/425/426/427's
  reporting shape unchanged. The handler
  moves nothing and tells the sim
  nothing.

## Recorded choices and gaps

- **No stay/leave surface exists:** the
  page never gets to hold the wearer on
  a prim. Showing the dialog text and
  letting the wearer choose to stay —
  a panel surface, a per-face opt-in —
  is Joe's call, unbuilt.
- Whether Horizon OS's WebView delivers
  this callback for the offscreen page
  exactly as stock Android documents is
  a device check for the first Quest
  run; a guard the platform never
  delivers simply never reports (and
  never blocks, since no platform dialog
  is shown for it either).
- HOME/reload, Asset Blacklist and
  downloads staying unsupported remain
  Joe's calls, unbuilt.

Harness section 482
(`tools/ProbeHarnessMediaBeforeUnload.kt`),
8 checks: classification (object/parcel,
playing/paused, all refused), status
lines (face/parcel, no URL/message),
platform pins (the override confirms the
result and returns true, report
current-only through the pure model,
rides the standing chrome client),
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
navigated away from on a real media prim)
or the next M6 parity piece; HOME/reload
and Asset Blacklist only if Joe wants.

## Landing

Step landed Dec 16, 2026: remote
96e92b41bb47211492491b97dcad01eb10c1b78c,
tree e17e5be354ebc4b31717768b608904aa410099e5
verified local = remote, sync gate OK,
422 ref-create standing, patch_ref 200,
head re-read separately. Verify: harness
section 482 all PASS (5717 total) and the
Android compile stage passed, then the
native stage stopped exit 127 -- the
NDK r27c tree is gone from this VM (disk
cleanup; no download taken, source-only).
This step touches no native code, so the
stages covering it passed; the native
check is owed once an NDK stands again.
UNVERIFIED-ON-DEVICE.
