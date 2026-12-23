# M6 step 686 — media WebViews pin outline spot shadow color

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `a168a38d25a92a957ae17f528daa2ad568753fa5`
(local `8745c62d04da69a9dedbe50ba7598425b782cff7`,
tree `72abdcc9e71ec0ef855295228627effbfc9a2407`
verified local = remote).

## The gap

Outline spot shadow color was unset
anywhere in the media source, so a
theme or platform style setting
`android:outlineSpotShadowColor`
could tint the container's spot
shadow the wearer never chose. The
ambient pin (step 685) covered only
the ambient shadow color.

## The fix

`lockDownOutlineSpotShadowColor` in
`AndroidMediaDecoderSource.kt` pins
`outlineSpotShadowColor` to black
(`android.graphics.Color.BLACK`, the
platform default) at creation.
It runs on the standing page (before
JavaScript is enabled, after
`lockDownOutlineAmbientShadowColor`)
and the throwaway new-window transport,
like the steps 591-685 lockdowns. The
page's own rendering is untouched.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied shadow
  color on the container).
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

Harness section 740, 8 checks, 8218
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 739 adjacency moved to the
step-686 call that now follows the
outline ambient shadow color pin. Whole
`verify.sh`: section 740 all 8 PASS,
harness PASS, Android compile passed;
native 127, NDK gone.
