# M6 step 706 — media WebViews pin drawing cache background color

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `8565f79f7967454ee0b3cdac8ce3a860b14a0cc2`
(local `12b851a673a6e000ece906d1ce5dd9d59b43d162`,
tree `129f33dc6774816ad24567729f0d687c1f026299`
verified local = remote).

## The gap

Drawing cache background colour was
unset anywhere in the media source,
so a theme or platform style setting
`android:drawingCacheBackgroundColor`
could change container drawing cache
background colour in a way the
wearer never chose. The drawing
cache quality pin (step 705) did not
cover it.

## The fix

`lockDownDrawingCacheBackgroundColor`
in `AndroidMediaDecoderSource.kt`
pins it to transparent at creation
(the platform default). It runs on
the standing page (before JavaScript
is enabled, after
`lockDownDrawingCacheQuality`) and
the throwaway new-window transport,
like the steps 591-705 lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied
  drawing cache background colour on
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

Harness section 760, 8 checks, 8378
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 759 adjacency moved to the
step-706 call that now follows the
drawing cache quality pin. Whole
`verify.sh` — section 760 all 8 PASS,
no FAIL, harness PASS, Android
compile passed; native 127, NDK gone.
