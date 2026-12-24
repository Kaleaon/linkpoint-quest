# M6 step 750 — media WebViews pin animation matrix to none

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `cb1c40ee579cce6b079d874035d58b7185b91e67`
(local `cad78cbdb9cfa9bf43e19dfee7606b48c6e32da2`,
tree `f56580e9e12f57660031a3486592c40d1b37e00c`
verified local = remote).

## The gap

Animation matrix was unset anywhere
in the media source, so nothing
refused a matrix transforming the
container wearer never chose. The
hierarchy change listener pin (step
749) and the transition-alpha pin
(step 748) did not cover it.
`setAnimationMatrix` confirmed in the
android-34 android.jar via javap.

## The fix

`lockDownAnimationMatrix` in
`AndroidMediaDecoderSource.kt` pins
it to none (the platform default) at
creation. It runs on the standing
page (before JavaScript is enabled,
after `lockDownOnHierarchyChangeListener`)
and the throwaway new-window
transport, like the steps 591-749
lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own content: left
  standing deliberately (this pin only
  refuses an animation matrix for
  the container).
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

Harness section 804, 8 checks, 8730
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 803 adjacency moved to the
step-750 call that now follows the
hierarchy-change-listener pin.
Verify whole `verify.sh` — section 804
PASS (all 8), no FAIL, Android compile
passed, native 127 (NDK gone).
