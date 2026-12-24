# M6 step 740 — media WebViews pin will-not-cache-drawing to false

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `9437af07556af6abc7a5cee309b2b3627218b480`
(local `e6867b72ceeab4fafc8f266d3a7c6ab2c8d2deba`,
tree `f1ed92cae3b21ae14fa7880f3cc3373b0952a439`
verified local = remote).

## The gap

Will-not-cache-drawing was unset
anywhere in the media source, so
nothing refused a flag suppressing
the container's drawing cache in a
way the wearer never chose. The
will-not-draw pin (step 739) and the
system gesture exclusion rects pin
(step 738) did not cover it.

## The fix

`lockDownWillNotCacheDrawing` in
`AndroidMediaDecoderSource.kt` pins
it to false at creation — the
platform default. It runs on the
standing page (before JavaScript is
enabled, after `lockDownWillNotDraw`)
and the throwaway new-window
transport, like the steps 591-739
lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own content: left
  standing deliberately (this pin only
  refuses will-not-cache-drawing for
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

Harness section 794, 8 checks, 8650
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 793 adjacency moved to the
step-740 call that now follows the
will-not-draw pin.
Verify: first whole `verify.sh` —
section 794 PASS (all 8), one
unrelated timing failure (texture
fetcher); rerun whole — harness PASS
(no FAIL), Android compile passed,
native 127 (NDK gone).
