# M6 step 707 — media WebViews pin drawing cache enabled

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `de94fec04b904e90d2828d406a01b4c34bb99fe6`
(local `27e486c5b730ebd58e89fe971db54dc52b9d8f31`,
tree `a8215188b037ad734c00df81751b307061ea1ba9`
verified local = remote).

## The gap

Drawing cache enabled was
unset anywhere in the media source,
so a theme or platform style setting
`android:drawingCacheEnabled`
could enable the container drawing
cache in a way the
wearer never chose. The drawing
cache background colour pin
(step 706) did not
cover it.

## The fix

`lockDownDrawingCacheEnabled`
in `AndroidMediaDecoderSource.kt`
pins it disabled at creation
(the platform default). It runs on
the standing page (before JavaScript
is enabled, after
`lockDownDrawingCacheBackgroundColor`) and
the throwaway new-window transport,
like the steps 591-706 lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied
  drawing cache on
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

Harness section 761, 8 checks, 8386
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 760 adjacency moved to the
step-707 call that now follows the
drawing cache background colour
pin. Whole
`verify.sh` (first run: section 761
PASS, one unrelated texture-fetcher
timing failure; rerun — section 761 all 8 PASS,
no FAIL, harness PASS, Android
compile passed; native 127, NDK gone.
