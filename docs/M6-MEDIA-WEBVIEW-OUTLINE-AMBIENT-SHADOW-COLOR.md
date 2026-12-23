# M6 step 685 — media WebViews pin outline ambient shadow color

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `652bade8832e8c6faf0ec5caeb334d506bb877ce`
(local `5200b0f68c5b292c4a99b0d2bb14d60f53ce4ef1`,
tree `f7f66e7965b2d498d70d201f27fc4005587a0acc`
verified local = remote).

## The gap

Outline ambient shadow color was unset
anywhere in the media source, so a
theme or platform style setting
`android:outlineAmbientShadowColor`
could tint the container's ambient
shadow the wearer never chose. The
tint mode pins (steps 683-684) covered
only the background and foreground
blend modes.

## The fix

`lockDownOutlineAmbientShadowColor` in
`AndroidMediaDecoderSource.kt` pins
`outlineAmbientShadowColor` to black
(`android.graphics.Color.BLACK`, the
platform default) at creation.
It runs on the standing page (before
JavaScript is enabled, after
`lockDownForegroundTintMode`)
and the throwaway new-window transport,
like the steps 591-684 lockdowns. The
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

Harness section 739, 8 checks, 8210
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 738 adjacency moved to the
step-685 call that now follows the
foreground tint mode pin. Whole
`verify.sh`: section 739 all 8 PASS,
harness PASS, Android compile passed;
native 127, NDK gone.
