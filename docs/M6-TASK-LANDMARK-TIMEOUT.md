# M6 step 847 — task-contents and landmark fetches get a clock

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire: nothing extra is sent —
an unanswered ask simply ends when its window runs out
(the contents expiry sends the AbortXfer the abandon path
already owned, step 373).

## Survey

Step 846's candidate, verified in code: the task-contents
fetch (`taskFetchObjectId` / `VrTaskContents.markLoading`,
step 189) and the Landmarks folder fetch
(`landmarkLoading`, step 21) carried no timeout clock at
all — no `RequestedAtMs` field for either.

- Task contents: the fetch's own header said it plainly —
  "Best-effort, no timeout, no retry: a simulator that
  never answers the request leaves the view reading
  LOADING...". Worse than the narration: REFRESH is a
  no-op while a fetch is in flight
  (`TaskContentsRefresh.AlreadyLoading`) and reopening
  the same object early-returns on the in-flight mark,
  so an unanswered `RequestTaskInventory` — or a
  download stalled mid-xfer — wedges that object's
  contents for the login. Only opening another object
  escaped it (the abandon path). And expiry alone would
  not have un-wedged it: the connect's fetch would
  still stand non-idle for the same object, so
  `requestTaskInventory` would refuse the retry.
- Landmarks: not forever, but wedged all the same. The
  HTTP post underneath (`InventoryFetch.fetch`) gives
  up at 60 s; until it does the picker reads LOADING...
  and `openLandmarkPicker` returns early on the
  standing `landmarkLoading` flag, so reopening cannot
  retry for twice the record window, with no word why.
  A reply landing after a fresh login would also merge
  the old account's folder into the new one's inventory
  — nothing named which fetch a completion belonged to.

## Fix

- `VrTaskContents.expireAskIfTimedOut(id, requestedAtMs,
  nowMs)`: past the record window (step 845's
  `recordRequestExpired` — 30 s, backwards clock
  included) a still-loading object marks failed, a
  cached list kept on show, a late list still lands.
  Inside the window, with no ask outstanding, for
  another object, or once answered, nothing changes.
- `RegionConnect.abandonTaskInventory()`: the tick's
  expiry abandons the connect's fetch beside the
  failed mark (AbortXfer for a download in flight,
  step 373's `abandon()`), so the same object's retry
  is not refused by the dead download. No listener
  fires — the activity already marked it failed.
- The activity carries `taskFetchRequestedAtMs` /
  `landmarkRequestedAtMs`, set when the ask actually
  goes out, cleared on a send with nowhere to go
  (contents), on landing/failure, on a fresh login
  (landmark also Exit VR), and by the tick.
- `onRecordRequestTick` ages both asks out whether or
  not the view is open — the covenant rule. The status
  lines only rewrite their own blank/loading narration
  (`taskContentsStatusAfterTimeout` /
  `landmarkStatusAfterTimeout`: both asks narrate
  nothing stored, the rows read LOADING...), so a
  copy/move/delete instruction or a teleport
  confirmation standing over the re-ask is never wiped
  — step 845's rule. The contents status only rewrites
  when the expired object is the open one.
- The landmark fetch carries a generation
  (`landmarkFetchGeneration`): expiry and a fresh
  login bump it, so the late HTTP reply drops whole —
  it can neither clear a retry's loading flag nor
  merge one login's folder into another's.

## Verification

Harness section 901, 10 checks
(tools/ProbeHarnessTaskLandmarkTimeout.kt): first ask
expires, inside-window stands, cached list kept with a
late list landing, no clock / other object / answered
never expire, backwards clock, both status helpers'
blank-narration vs confirmation, and the activity +
connect carrying the clocks and the abandon.
`verify.sh` compile list updated.

## Still owed

First run on a Quest: an unanswered contents ask
watching REFRESH come back at 30 s, and a slow landmark
fetch naming NO ANSWER instead of wedging reopen.
Layer 2 / face social cues remain blocked on the
linkpoint-base gaze→LookAt surface. Next candidate:
the inventory folder fetch (`inventoryLoadingFolder`)
shares the landmark fetch's 60 s HTTP shape with no
clock of its own — survey-verify.

## Landing

Step landed Dec 25, 2026: remote
8ffbca256095dfd0917ed08e93178e98a35fbda2, tree
ee910cec982be12d44dfd876e14d9ea6d33e471c verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: whole `verify.sh` run — section 901 all 10
PASS (9525 total), one known unrelated connect-timing
flake (GetMesh fallback; reruns of the compiled
harness rotated through two other connect flakes,
9524 PASS / 1 FAIL each, section 901 clean every
run); Android compile stage standalone from the same
script lines ANDROID_STAGE_OK; native 127 expected
(NDK gone). UNVERIFIED-ON-DEVICE.
