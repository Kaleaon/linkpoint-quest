# M6 step 753 — media WebViews pin initial scale to zero

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `31e8df074a4407e641c8da6303165a3dab6eefd3`
(local `82979ccf1b7783d7b4ed8a9cbc77df9891d16a24`,
tree `2adfa396cd00b1788c648bac3fc0f19ae5f0fb2e`
verified local = remote).

## The gap

The initial scale was unset anywhere
in the media source, so nothing
refused a preset page scale wearer
never chose. The zoom pin covered
only the zoom controls, and the
layout animation listener pin (step
752) did not cover it.
`setInitialScale` confirmed in the
android-34 android.jar via javap.

## The fix

`lockDownInitialScale` in
`AndroidMediaDecoderSource.kt` pins
it to zero (the platform default) at
creation. It runs on the standing
page (before JavaScript is enabled,
after `lockDownLayoutAnimationListener`)
and the throwaway new-window
transport, like the steps 591-752
lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own content: left
  standing deliberately (this pin only
  refuses a preset initial scale for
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

Harness section 807, 8 checks, 8754
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 806 adjacency moved to the
step-753 call that now follows the
layout animation listener pin.
Verify whole `verify.sh` — section
807 PASS (all 8), harness PASS (no
FAIL), Android compile passed,
native 127 (NDK gone).
