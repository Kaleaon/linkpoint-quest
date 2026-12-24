# M6 step 752 — media WebViews pin layout animation listener to none

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `8643a3cfb94a8f3762c53b0cb4d6ca60dd81d0d1`
(local `e5809b6ab25add3b46fe72dda96d15ab9217028b`,
tree `33dc5b4f7ef171aa3c87a80f35adfcd6c507471c`
verified local = remote).

## The gap

The layout animation listener was
unset anywhere in the media source,
so nothing refused a listener
reporting container layout-animation
events to code wearer never chose.
The layout animation pin covered
only the controller, and the
prefer-keep-clear rects pin (step
751) did not cover it.
`setLayoutAnimationListener`
confirmed in the android-34
android.jar via javap.

## The fix

`lockDownLayoutAnimationListener` in
`AndroidMediaDecoderSource.kt` pins
it to none (the platform default) at
creation. It runs on the standing
page (before JavaScript is enabled,
after `lockDownPreferKeepClearRects`)
and the throwaway new-window
transport, like the steps 591-751
lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own content: left
  standing deliberately (this pin only
  refuses a layout-animation listener
  for the container).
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

Harness section 806, 8 checks, 8746
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 805 adjacency moved to the
step-752 call that now follows the
prefer-keep-clear rects pin, and the
layout-animation section's helper
count narrowed to
`lockDownLayoutAnimation(` so the
listener helper does not inflate it.
Verify: first whole `verify.sh`
section 806 PASS (all 8), one
unrelated timing failure (GetMesh
fallback) plus that helper count;
rerun whole — harness PASS (no
FAIL), Android compile passed,
native 127 (NDK gone).
