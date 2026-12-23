# M6 step 725 — media WebViews pin scroll change listener to null

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `7b27268ea3879a4ca4a3df2d7a26b79e183d2327`
(local `8986587cdd321c796f34d7780da5c23fe1bc6e31`,
tree `69104dad3fb8c2c316500ed578a73b542447c6ec`
verified local = remote).

## The gap

Scroll change listener was unset
anywhere in the media source, so
nothing refused a listener that would
report the container's scrolling to
code the wearer never chose. The
window insets animation callback pin
(step 724) and the scroll capture
callback pin (step 721) did not cover
it.

## The fix

`lockDownOnScrollChangeListener` in
`AndroidMediaDecoderSource.kt` pins it
to null at creation — the platform
default. It runs on the standing page
(before JavaScript is enabled, after
`lockDownWindowInsetsAnimationCallback`)
and the throwaway new-window
transport, like the steps 591-724
lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own content: left
  standing deliberately (this pin only
  refuses a scroll change listener for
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

Harness section 779, 8 checks, 8530
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 778 adjacency moved to the
step-725 call that now follows the
window-insets-animation-callback pin.
Verify: first whole `verify.sh`
section 779 PASS (all 8), one
unrelated timing failure (texture
fetcher); rerun whole — harness PASS
(no FAIL), Android compile passed,
native 127 (NDK gone).
