# M6 step 705 — media WebViews pin drawing cache quality

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `040631f28509398ef4c1c25e41d7a601943bf503`
(local `a0747f1aa273a2aafddf25112cec36e20c0b17a3`,
tree `7595501f4b434745b5a5d088014f2789b8a2a084`
verified local = remote).

## The gap

Drawing cache quality was unset
anywhere in the media source, so a
theme or platform style setting
`android:drawingCacheQuality` could
change container drawing cache
quality in a way the wearer never
chose. The animation cache pin (step
704) did not cover it.

## The fix

`lockDownDrawingCacheQuality` in
`AndroidMediaDecoderSource.kt` pins it
to auto at creation (the platform
default). It runs on the standing
page (before JavaScript is enabled,
after `lockDownAnimationCache`) and
the throwaway new-window transport,
like the steps 591-704 lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied
  drawing cache quality on the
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

Harness section 759, 8 checks, 8370
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 758 adjacency moved to the
step-705 call that now follows the
animation cache pin. Whole
`verify.sh` — section 759 all 8 PASS,
no FAIL, harness PASS, Android
compile passed; native 127, NDK gone.
