# M6 step 732 — media WebViews pin accessibility delegate to null

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `b055bddb9b78b3b3b8240127712ccd18cc5afb30`
(local `55a337357a275e4edfc225a6691847da0dc55c8c`,
tree `f2296d98600222b9bc182d0ec9059980befd0240`
verified local = remote).

## The gap

Accessibility delegate was unset
anywhere in the media source, so
nothing refused a delegate that would
intercept the container's accessibility
events and node info the wearer never
chose. The touch delegate pin (step
731) and the important-for-accessibility
pin did not cover it.

## The fix

`lockDownAccessibilityDelegate` in
`AndroidMediaDecoderSource.kt` pins it
to null at creation — the platform
default. It runs on the standing page
(before JavaScript is enabled, after
`lockDownTouchDelegate`) and the
throwaway new-window transport, like
the steps 591-731 lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own content: left
  standing deliberately (this pin only
  refuses an accessibility delegate for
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

Harness section 786, 8 checks, 8586
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 785 adjacency moved to the
step-732 call that now follows the
touch-delegate pin.
Verify: whole `verify.sh` section
786 PASS (all 8), harness PASS (no
FAIL), Android compile passed, native
127 (NDK gone).
