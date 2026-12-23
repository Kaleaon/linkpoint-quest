# M6 step 713 — media WebViews pin scroll capture hint auto

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `1643733abae5cbe515cdfb976e8df0dec6ef103e`
(local `1e5403dcc1904789d83b5c32919936ee14eab343`,
tree `9af28d031d7aaca16efafb5a0b03ed95924997ee`
verified local = remote).

## The gap

The scroll capture hint was unset
anywhere in the media source, so a
theme or platform style setting
`android:scrollCaptureHint` could
include or exclude the container
from scroll capture in a way the
wearer never chose. The
accessibility data sensitive pin
(step 712) and the scroll pins did
not cover it.

## The fix

`lockDownScrollCaptureHint`
in `AndroidMediaDecoderSource.kt`
pins it at creation to
`SCROLL_CAPTURE_HINT_AUTO`, the
platform default, guarded to
API 31+ (`S`; older runtimes have
no such switch). It runs on the
standing page (before JavaScript
is enabled, after
`lockDownAccessibilityDataSensitive`)
and the throwaway new-window
transport, like the steps 591-712
lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Scroll capture itself: a
  user-invoked system screenshot
  feature, left standing
  deliberately (this pin only
  refuses a theme-supplied hint on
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

Harness section 767, 8 checks, 8434
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 766 adjacency moved to the
step-713 call that now follows the
accessibility data sensitive pin.
Whole `verify.sh` — section 767 all
8 PASS, no FAIL, harness PASS,
Android compile passed; native 127,
NDK gone.
