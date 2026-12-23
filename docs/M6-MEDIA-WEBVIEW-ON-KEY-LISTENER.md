# M6 step 728 — media WebViews pin key listener to null

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `29c2ebedea4dca3b21335b20311a9eaa80daf0f2`
(local `f9f1c64b27bc70e0b98ea739609424377c536c56`,
tree `6c333a1ee0b4b82c18b032b79c15fdb912c56311`
verified local = remote).

## The gap

Key listener was unset anywhere in
the media source, so nothing refused
a listener that would receive the
container's key events for code the
wearer never chose. The click listener
pin (step 727) and the focusable pin
did not cover it.

## The fix

`lockDownOnKeyListener` in
`AndroidMediaDecoderSource.kt` pins it
to null at creation — the platform
default. It runs on the standing page
(before JavaScript is enabled, after
`lockDownOnClickListener`)
and the throwaway new-window
transport, like the steps 591-727
lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own content: left
  standing deliberately (this pin only
  refuses a key listener for the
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

Harness section 782, 8 checks, 8554
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 781 adjacency moved to the
step-728 call that now follows the
click-listener pin.
Verify whole `verify.sh` — section 782
PASS (all 8), no FAIL, Android compile
passed, native 127 (NDK gone).
