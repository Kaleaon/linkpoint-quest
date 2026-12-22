# M6 step 670 — media WebViews pin scroll indicators

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `21ce58ff73ff62de7c7e4311c556ecb31e8b6a92`
(local `0d9724b82eba19d8f33ec00bf5d892187bb8cac8`,
tree `3b0270a425d2b5cc85283a9ac87d2798b70a9889`
verified local = remote).

## The gap

Scroll indicators were unset anywhere
in the media source, so a theme or
platform style setting
`android:scrollIndicators` could draw
edge indicators over the media page
the wearer never chose. ScrollChrome
(step 599) pinned the bars themselves
and over-scroll, FadingEdges (610)
the fading edges, and ScrollBarStyle
(669) the bar style — none covered
the indicators.

## The fix

`lockDownScrollIndicators` in
`AndroidMediaDecoderSource.kt` pins
the indicators to `0` (the platform
default) at creation. It runs on the
standing page (before JavaScript is
enabled, after
`lockDownScrollBarStyle`) and the
throwaway new-window transport, like
the steps 591-669 lockdowns. No
indicators show; the page's own
rendering is untouched.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied scroll
  indicator on the container).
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

Harness section 724, 8 checks, 8090
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 723 adjacency moved to the
step-670 call that now follows the
scroll-bar-style pin. Whole
`verify.sh`: harness PASS (section 724
all 8, no FAIL) and the Android
compile passed; native 127, NDK gone.
