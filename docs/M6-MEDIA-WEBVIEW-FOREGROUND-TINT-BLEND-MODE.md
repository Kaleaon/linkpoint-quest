# M6 step 692 — media WebViews pin foreground tint blend mode

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `7af04270f5a6c47e3934785507390fc39cd6e663`
(local `5e6c91316ac8e1ff91e6deef6269de930fee82c5`,
tree `c66a22c04a8442fffedc39ae2c853e343a8a016f`
verified local = remote).

## The gap

Foreground tint blend mode was unset
anywhere in the media source, so a theme
or platform style setting
`android:foregroundTintBlendMode` could
blend the container tint in a mode the
wearer never chose. The background blend
pin (step 691) did not cover it.

## The fix

`lockDownForegroundTintBlendMode` in
`AndroidMediaDecoderSource.kt` pins
`foregroundTintBlendMode` to
`BlendMode.SRC_ATOP`, the platform
default, at creation.
It runs on the standing page (before
JavaScript is enabled, after
`lockDownBackgroundTintBlendMode`)
and the throwaway new-window transport,
like the steps 591-691 lockdowns. The
page's own rendering is untouched.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied blend
  mode on the container).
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

Harness section 746, 8 checks, 8266
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 745 adjacency moved to the
step-692 call that now follows the
background blend pin, and its pinned
count narrowed to the background
assignment (SRC_ATOP now appears
twice). Whole `verify.sh`: section 746
all 8 PASS, no FAIL — harness PASS,
Android compile passed; native 127,
NDK gone.
