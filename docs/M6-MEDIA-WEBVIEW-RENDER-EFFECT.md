# M6 step 747 — media WebViews pin render effect to none

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `762ef30154e51f9afb1c86acd8f1912b33517d62`
(local `90769be9539bd5ef0b3e914bdce00928184a6764`,
tree `da00bcfb74c5044419484ba32a02f9ae80819e94`
verified local = remote).

## The gap

Render effect was unset anywhere in
the media source, so nothing refused
a container render effect the wearer
never chose. The trackball pin
(step 746) and the transient-state
pin (step 745) did not cover it.
`setRenderEffect` confirmed in the
android-34 android.jar via javap.

## The fix

`lockDownRenderEffect` in
`AndroidMediaDecoderSource.kt` pins
it to none (the platform default) at
creation. It runs on the standing
page (before JavaScript is enabled,
after `lockDownMapTrackballToArrowKeys`)
and the throwaway new-window
transport, like the steps 591-746
lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own content: left
  standing deliberately (this pin only
  refuses a render effect for the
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

Harness section 801, 8 checks, 8706
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 800 adjacency moved to the
step-747 call that now follows the
trackball pin.
Verify: first whole `verify.sh` —
section 801 PASS (all 8), one
unrelated GetMesh-fallback check
failed; rerun whole — harness PASS
(no FAIL), Android compile passed,
native 127 (NDK gone).
