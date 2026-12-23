# M6 step 687 — media WebViews pin outline provider

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `8a1bf368e79125ab7eb108553f691edc089bdd3c`
(local `3b1a980ff765114b3eb75cddcd663303183eed8d`,
tree `f49a592410d5de5f3a407c8266053aefe16a9a2d`
verified local = remote).

## The gap

Outline provider was unset anywhere in
the media source, so a theme or platform
style could supply a custom outline
shaping the container's shadow and clip
the wearer never chose. The shadow-color
pins (steps 685-686) covered only the
ambient and spot shadow colors.

## The fix

`lockDownOutlineProvider` in
`AndroidMediaDecoderSource.kt` pins
`outlineProvider` to
`android.view.ViewOutlineProvider.BACKGROUND`,
the platform default, at creation.
It runs on the standing page (before
JavaScript is enabled, after
`lockDownOutlineSpotShadowColor`)
and the throwaway new-window transport,
like the steps 591-686 lockdowns. The
page's own rendering is untouched.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied outline
  on the container).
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

Harness section 741, 8 checks, 8226
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 740 adjacency moved to the
step-687 call that now follows the
outline spot shadow color pin. Whole
`verify.sh`: section 741 all 8 PASS,
harness PASS, Android compile passed;
native 127, NDK gone.
