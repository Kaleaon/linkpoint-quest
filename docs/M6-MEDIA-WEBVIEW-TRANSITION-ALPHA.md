# M6 step 748 — media WebViews pin transition alpha opaque

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `b7deb2aba306b4cbf66b48a4dc2735c97a3142a0`
(local `d82897492969f395b4930881186096cb67e06410`,
tree `5bc0c2ed778e9e6bd2a26b1e74f3700e8094e9e8`
verified local = remote).

## The gap

Transition alpha was unset anywhere in
the media source, so nothing refused a
translucent container transition the
wearer never chose. The render-effect
pin (step 747) and the trackball pin
(step 746) did not cover it.
`setTransitionAlpha` confirmed in the
android-34 android.jar via javap;
`alpha` itself was already pinned
opaque, transition alpha was not.

## The fix

`lockDownTransitionAlpha` in
`AndroidMediaDecoderSource.kt` pins
it opaque (the platform default) at
creation. It runs on the standing
page (before JavaScript is enabled,
after `lockDownRenderEffect`) and the
throwaway new-window transport, like
the steps 591-747 lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own content: left
  standing deliberately (this pin only
  refuses a translucent transition for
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

Harness section 802, 8 checks, 8714
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 801 adjacency moved to the
step-748 call that now follows the
render-effect pin.
Verify whole `verify.sh` — section 802
PASS (all 8), no FAIL, Android compile
passed, native 127 (NDK gone).
