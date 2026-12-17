# M6 step 425 — media JavaScript dialogs refused

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Steps 420/421/424 closed the silent-drop
family for downloads, new windows and
`window.close()`. Grep confirmed the next
member still real at step 425: no
`onJsAlert` / `onJsConfirm` / `onJsPrompt`
anywhere. That default is worse than
silent — Android's documented default
shows its own dialog containing the
message and suspends JavaScript execution
until the dialog is dismissed. The media
WebView is offscreen, drawn to a bitmap;
a platform dialog over it is not on the
face, not reachable with the laser, and
the page's script stays wedged behind it.
HOME/reload, Asset Blacklist and downloads
staying unsupported remain Joe's calls,
unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure decision model beside step 424's:
  `MediaJsDialogKind` (ALERT / CONFIRM /
  PROMPT), `MediaJsDialog` (REFUSED — the
  only answer this shell gives),
  `mediaJsDialog` (every kind, object and
  parcel alike, paused or playing: no
  input opens a dialog path, and the
  parameters stand so the rule is stated
  and tested over exactly the inputs a
  future dialog surface would have to
  re-decide), and `mediaJsDialogStatusLine`
  (`FACE n ALERT REFUSED` /
  `PARCEL PROMPT REFUSED`; neither the
  page URL nor the dialog text rides it —
  both are user content).
- `AndroidMediaDecoderSource`: the
  standing chrome client (steps 421/424)
  gains `onJsAlert` / `onJsConfirm` /
  `onJsPrompt`. Each resolves at once so
  the script resumes — an alert is
  acknowledged (`confirm()`), a confirm
  answers no (`cancel()`), a prompt
  answers nothing (`cancel()`) — returns
  true so no platform dialog shows, and
  a current decoder reports through the
  new `onJsDialog` callback. A stale
  decoder's dialog is still resolved (its
  script must not stay suspended) but
  reports nothing. The message, URL and
  prompt default are not read; the sim is
  never told.
- `QuestVrActivity` wires `onJsDialog`
  to `onMediaJsDialog`, which reports on
  the media controls panel when it shows
  that object, else on the touch status
  line (parcel media's only line) —
  steps 420/421/424's reporting shape
  unchanged. The handler moves nothing
  and tells the sim nothing.

## Recorded choices and gaps

- **Refusal, not a faked answer:** a
  confirm answering no and a prompt
  answering nothing are the answers a
  dismissed dialog gives; no wearer
  consent is invented. Showing the
  dialog text on the panel for a real
  answer (queue, laser buttons, script
  suspended meanwhile) is a later chunk,
  unbuilt — and the text would need the
  same user-content care every status
  line here already takes.
- `beforeunload` (`onJsBeforeUnload`) is
  deliberately not in this step: it guards
  a navigation the wearer ordered, so
  refusing it would trap the wearer on
  the page and allowing it silently would
  drop the page's unsaved-work warning.
  That answer is its own decision,
  recorded unbuilt.
- Permission requests (camera / mic /
  geolocation / file chooser) still take
  the platform defaults — denied for
  permission requests per Android's docs
  — and report nothing; explicit refusal
  + report there is the same family and
  a later chunk.
- Whether Horizon OS's WebView delivers
  these callbacks for the offscreen page
  exactly as stock Android documents is a
  device check for the first Quest run; a
  dialog the platform never delivers
  simply never reports.

Harness section 479
(`tools/ProbeHarnessMediaJsDialog.kt`),
8 checks: classification (every kind,
object/parcel, playing/paused, all
refused), status lines (face/parcel per
kind, no URL or text), platform pins
(each override resolves and returns
true, report current-only through the
pure model, rides the standing chrome
client), activity pins (wiring,
panel-else-touch report, handler never
navigates or controls the sim). No check
claims a WebView ran.

## Next

First Quest run (media draw/touch/drag/
type/ENTER + controls panel + link click
+ seek + download click + `_blank` link
+ BACK/FWD + a plain link to a download
+ a page that calls `window.close()` +
a page that calls `alert()`/`confirm()`
on a real media prim) or the next M6
parity piece (media permission requests
refused and reported); HOME/reload and
Asset Blacklist only if Joe wants.

## Landing

Step landed Dec 16, 2026: remote
579d5914be6f710219d5dbe78c741f50f7564506,
tree 1b4fdcd9e66c5931a69fabfdb1e9bae7a4325871
verified local = remote, sync gate OK,
422 ref-create standing, patch_ref 200,
head re-read separately. Verify: harness
section 479 all PASS (5691 total) and the
Android compile stage passed, then the
native stage stopped exit 127 -- the
NDK r27c tree is gone from this VM (disk
cleanup; no download taken, source-only).
This step touches no native code, so the
stages covering it passed; the native
check is owed once an NDK stands again.
UNVERIFIED-ON-DEVICE.
