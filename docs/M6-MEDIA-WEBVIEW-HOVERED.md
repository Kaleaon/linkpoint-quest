# M6 step 743 — media WebViews pin hovered state to false

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `3b0fb2e64e7e2a1b6d048a78bbb9c37e5736358d`
(local `b335c69d313ce685a9651575e20ae1a4e5a757dd`,
tree `fcf0d169be3b35ab66fde754e60dbfb6ac9cc5a2`
verified local = remote).

## The gap

Hovered state was unset anywhere in
the media source, so nothing refused
a hovered container state the
wearer never chose. The
pressed pin (step 742) and the
selected pin (step 741)
did not cover it. `setHovered`
confirmed in the android-34
android.jar via javap.

## The fix

`lockDownHovered` in
`AndroidMediaDecoderSource.kt` pins
it to false at creation — the
platform default. It runs on the
standing page (before JavaScript is
enabled, after
`lockDownPressed`) and
the throwaway new-window transport,
like the steps 591-742 lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own content: left
  standing deliberately (this pin only
  refuses hovered state for the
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

Harness section 797, 8 checks, 8674
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 796 adjacency moved to the
step-743 call that now follows the
pressed pin.
Verify: whole `verify.sh` — harness
PASS (no FAIL), Android compile
passed, native 127 (NDK gone).
