# M6 step 729 — media WebViews pin focus change listener to null

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `9e71a7fa53c3d6ed982ef7f0ed7c54d74b9a6298`
(local `8e94d98177db49d9276789aa721a6a7e53dfc588`,
tree `97428e0dee0eb4356989352431d4067c64c9f205`
verified local = remote).

## The gap

Focus change listener was unset anywhere in
the media source, so nothing refused
a listener that would receive the
container's focus changes for code the
wearer never chose. The key listener
pin (step 728) and the focusable pin
did not cover it.

## The fix

`lockDownOnFocusChangeListener` in
`AndroidMediaDecoderSource.kt` pins it
to null at creation — the platform
default. It runs on the standing page
(before JavaScript is enabled, after
`lockDownOnKeyListener`)
and the throwaway new-window
transport, like the steps 591-728
lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own content: left
  standing deliberately (this pin only
  refuses a focus change listener for the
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

Harness section 783, 8 checks, 8562
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 782 adjacency moved to the
step-729 call that now follows the
key-listener pin.
Verify whole `verify.sh` — section 783
PASS (all 8), no FAIL, Android compile
passed, native 127 (NDK gone).
