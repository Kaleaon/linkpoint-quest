# M6 step 727 — media WebViews pin click listener to null

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `1e98f036ce0ec3b4e436de01118a2b602cd325e9`
(local `a77eb94d7233d6b602c41237a1c2e29f35480e6c`,
tree `e73fc71e3363751ebf63d1dfdf79d602d1d9b69b`
verified local = remote).

## The gap

Click listener was unset anywhere in
the media source, so nothing refused
a listener that would receive the
container's clicks for code the
wearer never chose. The touch listener
pin (step 726) and the clickable pin
did not cover it.

## The fix

`lockDownOnClickListener` in
`AndroidMediaDecoderSource.kt` pins it
to null at creation — the platform
default. It runs on the standing page
(before JavaScript is enabled, after
`lockDownOnTouchListener`)
and the throwaway new-window
transport, like the steps 591-726
lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own content: left
  standing deliberately (this pin only
  refuses a click listener for the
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

Harness section 781, 8 checks, 8546
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 780 adjacency moved to the
step-727 call that now follows the
touch-listener pin.
Verify whole `verify.sh` — section 781
PASS (all 8), no FAIL, Android compile
passed, native 127 (NDK gone).
