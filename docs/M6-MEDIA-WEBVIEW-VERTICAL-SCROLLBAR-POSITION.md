# M6 step 671 — media WebViews pin vertical scrollbar position

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `dabe870c82363780a449eba552d3c2226b22f9af`
(local `f374635615d345d197ff5db003511fbceb759d5c`,
tree `fddc6ced74d8e90d9e9ee4c6576d441438d440f2`
verified local = remote).

## The gap

The vertical scrollbar position was
unset anywhere in the media source, so
a theme or platform style setting
`android:verticalScrollbarPosition`
could move the bar to an edge the
wearer never chose. ScrollChrome
(step 599) pinned the bars themselves
and over-scroll, FadingEdges (610)
the fading edges, ScrollBarStyle
(669) the bar style, and
ScrollIndicators (670) the indicators
— none covered the position.

## The fix

`lockDownVerticalScrollbarPosition` in
`AndroidMediaDecoderSource.kt` pins
`View.SCROLLBAR_POSITION_DEFAULT`
(the platform default) at creation. It
runs on the standing page (before
JavaScript is enabled, after
`lockDownScrollIndicators`) and the
throwaway new-window transport, like
the steps 591-670 lockdowns. The
page's own rendering is untouched.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied
  scrollbar position on the container).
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

Harness section 725, 8 checks, 8098
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 724 adjacency moved to the
step-671 call that now follows the
scroll-indicators pin. Whole
`verify.sh`: harness PASS (section 725
all 8, no FAIL) and the Android
compile passed; native 127, NDK gone.
