# M6 step 726 — media WebViews pin touch listener to null

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `dc90a113abe1eec2d93544606a8064c40a475c1f`
(local `7d33a4f9e923a8c52b7355c5839ca3394edf68af`,
tree `1c92163aa0b0b4d072be506964059c08be33ca62`
verified local = remote).

## The gap

Touch listener was unset anywhere in
the media source, so nothing refused
a listener that would intercept the
container's touches for code the
wearer never chose. The scroll change
listener pin (step 725) and the
obscured-touches pin did not cover
it.

## The fix

`lockDownOnTouchListener` in
`AndroidMediaDecoderSource.kt` pins it
to null at creation — the platform
default. It runs on the standing page
(before JavaScript is enabled, after
`lockDownOnScrollChangeListener`)
and the throwaway new-window
transport, like the steps 591-725
lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own content: left
  standing deliberately (this pin only
  refuses a touch listener for the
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

Harness section 780, 8 checks, 8538
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 779 adjacency moved to the
step-726 call that now follows the
scroll-change-listener pin.
Verify whole `verify.sh` — section 780
PASS (all 8), no FAIL, Android compile
passed, native 127 (NDK gone).
