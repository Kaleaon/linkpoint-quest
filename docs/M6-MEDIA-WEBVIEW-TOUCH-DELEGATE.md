# M6 step 731 — media WebViews pin touch delegate to null

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `491de9e0ee5b238d837c497c7fc0ba111896d656`
(local `14a4523e66ebf5388f4287acf22e21253d25e536`,
tree `a01b4a39be20770b3e1caa00217afbff5f51faa0`
verified local = remote).

## The gap

Touch delegate was unset anywhere in
the media source, so nothing refused a
delegate that would expand the
container's touch area beyond its bounds
the wearer never chose. The create
context menu listener pin (step 730)
and the touch listener pin (step 726)
did not cover it.

## The fix

`lockDownTouchDelegate` in
`AndroidMediaDecoderSource.kt` pins it
to null at creation — the platform
default. It runs on the standing page
(before JavaScript is enabled, after
`lockDownOnCreateContextMenuListener`)
and the throwaway new-window
transport, like the steps 591-730
lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own content: left
  standing deliberately (this pin only
  refuses a touch delegate for the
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

Harness section 785, 8 checks, 8578
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 784 adjacency moved to the
step-731 call that now follows the
create-context-menu-listener pin.
Verify: whole `verify.sh` section
785 PASS (all 8), harness PASS (no
FAIL), Android compile passed, native
127 (NDK gone).
