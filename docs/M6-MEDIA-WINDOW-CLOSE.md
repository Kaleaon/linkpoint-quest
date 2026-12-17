# M6 step 424 — media window close refused

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Step 421 (new windows routed in place)
recorded the gap plainly: "`window.close()`
on the standing page does nothing (no
chrome-client close handling): the face's
page is the wearer's media, not the page's
to close. Recorded, not faked." Grep
confirmed it still real at step 424:
`onCloseWindow` appeared nowhere, so a
page that tried to close itself vanished
into the platform default and the wearer
was told nothing — the same silent-drop
shape steps 420/421 closed for downloads
and new windows. Steps 422/423 landed
history and the link HEAD probe; this is
the remaining recorded piece of that
family. HOME/reload, Asset Blacklist and
downloads staying unsupported remain
Joe's calls, unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure decision model beside step 421's:
  `MediaWindowClose` (REFUSED — the only
  answer this shell gives),
  `mediaWindowClose` (object and parcel
  alike, paused or playing: no input
  opens a close path, and the parameters
  stand so the rule is stated and tested
  over exactly the inputs a future close
  surface would have to re-decide), and
  `mediaWindowCloseStatusLine`
  (`FACE n CLOSE REFUSED` /
  `PARCEL CLOSE REFUSED`; no URL rides
  it — the platform hands over none, and
  the standing page's URL is user content).
- `AndroidMediaDecoderSource`: the
  standing chrome client (step 421)
  gains `onCloseWindow`. A current
  decoder's page asking to close reports
  through the new `onWindowClose`
  callback; nothing is destroyed,
  stopped or navigated, and the sim is
  never told. A stale decoder's page
  reports nothing.
- `QuestVrActivity` wires `onWindowClose`
  to `onMediaWindowClose`, which reports
  on the media controls panel when it
  shows that object, else on the touch
  status line (parcel media's only line)
  — steps 420/421's reporting shape
  unchanged. The handler moves nothing
  and tells the sim nothing.

## Recorded choices and gaps

- **One surface per face stands**
  (step 421): there is no second window
  whose close could be honoured, and
  whether one should exist is Joe's
  call. Until then a close is an
  explicit refusal — never a faked
  close, and no longer a silent one.
- A page that closes itself after a
  flow (a login popup pattern) keeps
  standing on its final page; BACK/FWD
  (step 422) and the controls panel are
  the wearer's way onward. Whether a
  close should instead navigate back
  is unpinned and unbuilt.
- Whether Horizon OS's WebView delivers
  `onCloseWindow` for a script-opened
  window routed in place, and for the
  standing page itself, is a device
  check for the first Quest run; a
  close the platform never delivers
  simply never reports, and the page
  stands either way.
- Page-start escapes and history moves
  stay unprobed for Content-Disposition
  (step 423's recorded reasoning: the
  request has already gone out, the
  history target already loaded once);
  HOME/reload and Asset Blacklist
  remain Joe's calls.

Harness section 478
(`tools/ProbeHarnessMediaWindowClose.kt`),
7 checks: classification (object/parcel,
playing/paused, all refused), status
lines (face/parcel, no URL), platform
pins (close handler reports through the
pure model, stale silent, no destroy/
stop/load/navigation in the handler,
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
+ a page that calls `window.close()` on
a real media prim) or the next M6 parity
piece; HOME/reload and Asset Blacklist
only if Joe wants.

## Landing

Step landed Dec 16, 2026: remote
54c3f7802e48da4136c043d4f251a76e3b242efd,
tree 7b51cb012442b3679e9a1f7e593caf38bcace0d9
verified local = remote, sync gate OK,
422 ref-create standing, patch_ref 200,
head re-read separately. Verify: harness
section 478 all PASS (5683 total) and the
Android compile stage passed, then the
native stage stopped exit 127 -- the
NDK r27c tree is gone from this VM (disk
cleanup; no download taken, source-only).
This step touches no native code, so the
stages covering it passed; the native
check is owed once an NDK stands again.
UNVERIFIED-ON-DEVICE.
