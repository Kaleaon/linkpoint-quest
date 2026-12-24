# M6 step 739 — media WebViews pin will-not-draw to false

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `b9374072e765c1dc895e3845f694be90ec144096`
(local `522cdc295284d51d218fa96cd4ea1eb614c341c0`,
tree `67590782f453d69a1b3269ad811d1da72ddecec1`
verified local = remote).

## The gap

Will-not-draw was unset anywhere in
the media source, so nothing refused
a flag suppressing the container's
own drawing in a way the wearer never
chose. The system gesture exclusion
rects pin (step 738) and the clip
bounds pin (step 737) did not cover
it.

## The fix

`lockDownWillNotDraw` in
`AndroidMediaDecoderSource.kt` pins
it to false at creation — the
platform default. It runs on the
standing page (before JavaScript is
enabled, after
`lockDownSystemGestureExclusionRects`)
and the throwaway new-window
transport, like the steps 591-738
lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own content: left
  standing deliberately (this pin only
  refuses will-not-draw for the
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

Harness section 793, 8 checks, 8642
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 792 adjacency moved to the
step-739 call that now follows the
system gesture exclusion rects pin.
Verify: first whole `verify.sh` —
section 793 PASS (all 8), one
unrelated timing failure (region
crossing re-enter); rerun whole —
harness PASS (no FAIL), Android
compile passed, native 127 (NDK gone).
