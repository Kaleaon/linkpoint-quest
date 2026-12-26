# M6 step 869 — the activity's transient state belongs to its login

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire.

## Survey

Step 868's candidate: activity-side transient state across
a re-login — follow, sit target, mediaTap / mediaTouch,
walk-to-sit — for old-login state judging neither identity
nor generation.

Most already clear, and the harness now pins why:

- **Follow stands cleared.** `followState` / `followControl`
  / `followWaiting` / `followRunning` reset on a fresh
  login, on Exit VR, and on every region change, kick and
  teleport arrival — the target is a resident of the old
  region, and the steering dies with it, so a re-login
  never walks at the old target.
- **Walk-to-sit stands cleared.** `cancelWalkToSit()` rides
  every follow clear above, plus arrival, loss, stick and
  the second SIT tap. Its target id and local id never
  outlive the login or region that numbered them.
- **Sit stands cleared.** `sitState` (pose, touched object
  full id + local id, sitting object) and `sitStatus`
  reset on a fresh login; Exit VR resets the pose and
  `closeChatPanel` clears the status with the view. A
  fresh login's avatar starts standing, and the old
  login's touched object is not the new one's target.
- **The touch result stands cleared.** `touchStatus`
  clears on a fresh login (step 23), so the status line
  never names the old login's local id in the new region.

The real set was the media hold's two local ids.
`mediaTapLocalId` and `mediaTouchLocalId` cleared only on
a release (a grab overwrites both, so an ordinary next
grab was safe) — but a hold can end without a release:
re-login from the flat form while the trigger is held, or
Exit VR mid-hold, which stops the loop before any release
event exists. A local id is one region's numbering under
one login; the same number under the next login is a
different object. Left standing, a drag move or release
after the re-login was judged against that different
object: the tap mark suppressed its inspector and kept a
stale label, the touch mark diverted its drag updates
into a page touch the new session never began and ended
that non-touch on release. On Exit VR the session's own
page touch also stood, so the next VR session's first
grab — of any object — inherited `mediaTouchActive` and
was marked as the old hold.

## Fix

- Fresh login: both ids clear beside `touchStatus`. No
  `endMediaTouch` call — the old session's `disconnect()`
  already cancelled its page touch before the replace,
  and ending one on the new session is the very fault
  being removed.
- Exit VR: the standing session's page touch is
  cancelled (`endMediaTouch(cancel = true)` — the hold
  was taken away, the panel-opening / page-death /
  disconnect semantics) and both ids clear beside the
  follow clear, after the loop has stopped and joined.

Threading follows the standing precedents: the ids are
loop-thread state, cleared on the UI thread at fresh
login exactly as `touchStatus` already is, and on the
Exit VR worker after the loop join exactly as the sit
pose already is.

## Harness

Section 923, 10 checks (source-shape, the established
style): doc referenced, fresh-login clear beside the
touch result, Exit VR cancel + clear, grab overwrite and
release clear stand, old-session disconnect cancel
stands, and the standing clears pinned — follow,
walk-to-sit, sit, touch result.

## First Quest run

Hold a media object so its page takes the touch, then
re-login as a different account from the flat form
without releasing: the first tap in the new region opens
its inspector and drags its object normally, and no page
touch ends that never began. Exit VR mid-hold and
re-enter: the page got its cancel, and the first grab is
an ordinary grab, not the old hold. Follow, walk-to-sit
and sit behave across the re-login as before — all
start fresh.

## Landing

Remote `1ac075a24ad709059ef7de0aed8f12fa10d8f195`
(tree `7f5ba229705a0e00568110fa3570a21596f2dc71`,
verified local = remote; gate OK, 422 standing,
patch 200, head re-read separately after the patch).
Harness section 923, 10 checks, 9745 total; whole
verify.sh passed harness + Android compile, native
127 expected (NDK gone).
