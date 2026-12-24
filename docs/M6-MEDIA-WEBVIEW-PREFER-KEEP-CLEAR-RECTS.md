# M6 step 751 — media WebViews pin prefer-keep-clear rects to empty

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `7ffd64239cdbca0ae0db00e2fe17e3108cc490d5`
(local `03650a3d23bdfdece99960023ac6de070bc3ffd7`,
tree `a35e40cffdb514683d0d73ed61e29a771e4ed739`
verified local = remote).

## The gap

Prefer-keep-clear rects were unset
anywhere in the media source, so
nothing refused keep-clear rects
asking the system to keep floating
windows clear of parts of the
container wearer never chose. The
prefer-keep-clear pin (step 694)
covered only the boolean, and the
animation-matrix pin (step 750) did
not cover it.
`setPreferKeepClearRects` confirmed
in the android-34 android.jar via
javap.

## The fix

`lockDownPreferKeepClearRects` in
`AndroidMediaDecoderSource.kt` pins
them to empty (the platform default,
API 34+) at creation. It runs on the
standing page (before JavaScript is
enabled, after
`lockDownAnimationMatrix`) and the
throwaway new-window transport, like
the steps 591-750 lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own content: left
  standing deliberately (this pin only
  refuses keep-clear rects for the
  container).
- First-party cookie / DOM-storage
  persistence across faces: a later
  survey's call (clearing would break
  media-page sessions).
- Service-worker registration itself /
  worker network loads
  (`blockNetworkLoads`): refusing them
  could break pages whose loads are
  mediated by their worker; a later
  survey's / Joe's call.
- Text autosizing / layout algorithm:
  could change how authored pages lay
  out; a later survey's / Joe's call,
  not a chrome pin.

## Verification

Harness section 805, 8 checks, 8738
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 804 adjacency moved to the
step-751 call that now follows the
animation-matrix pin; section 748's
helper count narrowed to
`lockDownPreferKeepClear(` so the
rects helper does not inflate it,
and the five handwriting sections'
`UPSIDE_DOWN_CAKE` count moved 7 → 8
for the new API-34 guard.
Verify: first whole `verify.sh`
section 805 PASS (all 8), five
handwriting count failures; rerun
whole — harness PASS (no FAIL),
Android compile passed, native 127
(NDK gone).
