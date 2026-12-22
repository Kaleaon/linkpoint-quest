# M6 step 674 — media WebViews pin scrollbar fading

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `9990b7c71e7df5bd77f211159e73acaef4c8b82a`
(local `dd91794aa3a3d64fdd2164c933398fc538a1200b`,
tree `a1fb73bab0ccd93784cec469c60384927af45c18`
verified local = remote).

## The gap

Scrollbar fading was unset anywhere
in the media source, so a theme or
platform style setting
`android:fadeScrollbars` could make a
bar fade in and out over the media
page edge the wearer never chose.
ScrollChrome (step 599) disabled the
bars themselves, ScrollBarStyle (669)
the bar style, ScrollIndicators (670)
the indicators, VerticalScrollbarPosition
(671) the bar position, FadingEdgeLength
(672) the fade length, and ScrollBarSize
(673) the bar size — none covered
scrollbar fading.

## The fix

`lockDownScrollbarFading` in
`AndroidMediaDecoderSource.kt` pins
`setScrollbarFadingEnabled(false)` at
creation. It runs on the standing page
(before JavaScript is enabled, after
`lockDownScrollBarSize`) and the
throwaway new-window transport, like
the steps 591-673 lockdowns. The
page's own rendering is untouched.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied fading
  behaviour on the container).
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

Harness section 728, 8 checks, 8122
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 727 adjacency moved to the
step-674 call that now follows the
scroll-bar-size pin. Whole
`verify.sh`: first run section 728
all 8 PASS with two unrelated
connect-timing failures; second run
harness PASS (no FAIL) and the
Android compile passed; native 127,
NDK gone.
