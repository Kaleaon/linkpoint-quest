# M6 step 426 — media permission requests refused

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Step 425 closed the JavaScript-dialog
member of the silent-drop family and
recorded this one: permission requests
still took the platform defaults and
reported nothing. Grep confirmed it at
step 426: no `onPermissionRequest` and
no `onGeolocationPermissionsShowPrompt`
anywhere. Android's documented default
denies a permission request, so nothing
was being granted — but silently: a
media-prim page could ask for the
wearer's camera, microphone or location
and the wearer never learned it had
asked. HOME/reload, Asset Blacklist and
downloads staying unsupported remain
Joe's calls, unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure decision model beside step 425's:
  `MediaPermissionKind` (CAMERA / MIC-
  ROPHONE / GEOLOCATION / PROTECTED_MEDIA
  / MIDI / OTHER — coarse only),
  `mediaPermissionKind` (classifies a
  request's resource names; the most
  sensitive named wins, so the report
  never understates the ask),
  `MediaPermission` (REFUSED — the only
  answer this shell gives),
  `mediaPermission` (every kind, object
  and parcel alike, paused or playing:
  no input opens a grant path, and the
  parameters stand so the rule is stated
  and tested over exactly the inputs a
  future grant surface would have to
  re-decide), and
  `mediaPermissionStatusLine`
  (`FACE n CAMERA REFUSED` /
  `PARCEL GEOLOCATION REFUSED`; only the
  coarse kind rides it — never the
  origin, the page URL, or the exact
  resource list).
- `AndroidMediaDecoderSource`: the
  standing chrome client (steps
  421/424/425) gains `onPermissionRequest`
  (denied at once) and
  `onGeolocationPermissionsShowPrompt`
  (callback invoked false, false — not
  allowed, not retained), and a current
  decoder reports through the new
  `onPermissionRequest` callback. A stale
  decoder's ask is still refused but
  reports nothing. The origin is never
  read for display or logging (the
  geolocation callback receives it back
  only because the platform API requires
  the same string); the sim is never told.
- `QuestVrActivity` wires
  `onPermissionRequest` to
  `onMediaPermission`, which reports on
  the media controls panel when it shows
  that object, else on the touch status
  line (parcel media's only line) —
  steps 420/421/424/425's reporting shape
  unchanged. The handler moves nothing
  and tells the sim nothing.

## Recorded choices and gaps

- **No grant path exists:** the wearer's
  camera, microphone and location are
  never handed to a page standing on a
  prim. Granting anything — a per-face
  opt-in, a prompt on the panel, a
  retained decision — is Joe's call,
  unbuilt, and would need the same
  privacy care as eye tracking (opt-in,
  visible indicator, never logged).
- `beforeunload` (`onJsBeforeUnload`)
  remains its own decision, recorded
  unbuilt at step 425: it guards a
  navigation the wearer ordered.
- The file chooser (`onShowFileChooser`)
  still takes the platform default and
  reports nothing; explicit refusal +
  report there is the same family and a
  later chunk.
- Whether Horizon OS's WebView delivers
  these callbacks for the offscreen page
  exactly as stock Android documents is a
  device check for the first Quest run; an
  ask the platform never delivers simply
  never reports.

Harness section 480
(`tools/ProbeHarnessMediaPermission.kt`),
10 checks: classification (every kind,
object/parcel, playing/paused, all
refused), resource-to-kind mapping
(incl. most-sensitive-wins), status
lines (face/parcel per kind, coarse
only), platform pins (each override
denies and never grants, report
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
geolocation on a real media prim) or the
next M6 parity piece (media file chooser
refused and reported); HOME/reload and
Asset Blacklist only if Joe wants.

## Landing

Step landed Dec 16, 2026: remote
e387cbba54fc946c49891b48c70c706ae2c9e232,
tree f748617c708d58f95f8e0bdda709ed4c64419235
verified local = remote, sync gate OK,
422 ref-create standing, patch_ref 200,
head re-read separately. Verify: harness
section 480 all PASS (5701 total) and the
Android compile stage passed, then the
native stage stopped exit 127 -- the
NDK r27c tree is gone from this VM (disk
cleanup; no download taken, source-only).
This step touches no native code, so the
stages covering it passed; the native
check is owed once an NDK stands again.
UNVERIFIED-ON-DEVICE.
