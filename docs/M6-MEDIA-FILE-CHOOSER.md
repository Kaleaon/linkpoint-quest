# M6 step 427 — media file chooser refused

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Step 426 closed the permission-request
member of the silent-drop family and
recorded this one: the file chooser
still took the platform default and
reported nothing. Grep confirmed it at
step 427: no `onShowFileChooser`
anywhere. Android's documented default
refuses the ask, so no file was being
handed over — but silently: a
media-prim page could ask the wearer
to hand over a file from the headset
and the wearer never learned it had
asked. HOME/reload, Asset Blacklist and
downloads staying unsupported remain
Joe's calls, unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure decision model beside step 426's:
  `MediaFileChooser` (REFUSED — the only
  answer this shell gives),
  `mediaFileChooser` (object and parcel
  alike, paused or playing: no input
  opens a picker path, and the
  parameters stand so the rule is stated
  and tested over exactly the inputs a
  future picker surface would have to
  re-decide), and
  `mediaFileChooserStatusLine`
  (`FACE n FILE CHOOSER REFUSED` /
  `PARCEL FILE CHOOSER REFUSED`; neither
  the page URL nor any filename or
  accepted type rides it).
- `AndroidMediaDecoderSource`: the
  standing chrome client (steps
  421/424/425/426) gains
  `onShowFileChooser`, returning false —
  the platform cancels the ask and no
  file is delivered — and a current
  decoder reports through the new
  `onFileChooser` callback. A stale
  decoder's ask is still refused but
  reports nothing. The callback and the
  chooser params (accepted types,
  capture hint) are never read; the sim
  is never told.
- `QuestVrActivity` wires
  `onFileChooser` to
  `onMediaFileChooser`, which reports on
  the media controls panel when it shows
  that object, else on the touch status
  line (parcel media's only line) —
  steps 420/421/424/425/426's reporting
  shape unchanged. The handler moves
  nothing and tells the sim nothing.

## Recorded choices and gaps

- **No picker path exists:** the
  wearer's files are never handed to a
  page standing on a prim. A real
  picker — a panel surface, a per-face
  opt-in, a retained decision — is
  Joe's call, unbuilt, and would need
  the same privacy care as eye tracking
  (opt-in, visible indicator, never
  logged).
- `beforeunload` (`onJsBeforeUnload`)
  remains its own decision, recorded
  unbuilt at step 425: it guards a
  navigation the wearer ordered.
- Whether Horizon OS's WebView delivers
  this callback for the offscreen page
  exactly as stock Android documents is
  a device check for the first Quest
  run; an ask the platform never
  delivers simply never reports.

Harness section 481
(`tools/ProbeHarnessMediaFileChooser.kt`),
8 checks: classification (object/parcel,
playing/paused, all refused), status
lines (face/parcel, no URL/filename),
platform pins (the override returns
false and delivers no file, report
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
geolocation + a page with a file input
on a real media prim) or the next M6
parity piece; HOME/reload and Asset
Blacklist only if Joe wants.

## Landing

Step landed Dec 16, 2026: remote
1c6f5b02c1f0a3c9dccd9a8dab53178d06bdec8c,
tree 3752924e93b5a6409724b5f7fda3111176ed5cb6
verified local = remote, sync gate OK,
422 ref-create standing, patch_ref 200,
head re-read separately. Verify: harness
section 481 all PASS (5709 total) and the
Android compile stage passed, then the
native stage stopped exit 127 -- the
NDK r27c tree is gone from this VM (disk
cleanup; no download taken, source-only).
This step touches no native code, so the
stages covering it passed; the native
check is owed once an NDK stands again.
UNVERIFIED-ON-DEVICE.
