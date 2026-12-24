# M6 step 749 — media WebViews pin hierarchy change listener to none

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `b118e8d2af1a136aac5df8b32d26b25d9350eb59`
(local `ea082a3ce88fe85af90617fc9f3e226dfc063f3a`,
tree `453c8472e1199d25106e50a4446119755869a98e`
verified local = remote).

## The gap

Hierarchy change listener was unset
anywhere in the media source, so
nothing refused a listener reporting
container child changes to code the
wearer never chose. The transition-alpha
pin (step 748) and the render-effect
pin (step 747) did not cover it.
`setOnHierarchyChangeListener` confirmed
in the android-34 android.jar via javap
(on ViewGroup).

## The fix

`lockDownOnHierarchyChangeListener` in
`AndroidMediaDecoderSource.kt` pins
it to none (the platform default) at
creation. It runs on the standing
page (before JavaScript is enabled,
after `lockDownTransitionAlpha`) and the
throwaway new-window transport, like
the steps 591-748 lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own content: left
  standing deliberately (this pin only
  refuses a hierarchy listener for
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

Harness section 803, 8 checks, 8722
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 802 adjacency moved to the
step-749 call that now follows the
transition-alpha pin.
Verify whole `verify.sh` — section 803
PASS (all 8), no FAIL, Android compile
passed, native 127 (NDK gone).
