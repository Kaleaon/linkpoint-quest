# M6 step 676 — media WebViews pin scroll bar default delay before fade

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `3d439711cfa0e07dca5f1694890b822a1a05a878`
(local `4cb632c66f24c9d84f285f43baab79da334f12bc`,
tree `bf98b3f83345aad51f7c8f7186ae4bbe2f083067`
verified local = remote).

## The gap

Scroll bar default delay before fade
was unset anywhere in the media
source, so a theme or platform style
setting
`android:scrollbarDefaultDelayBeforeFade`
could hold a bar over the media page
edge the wearer never chose.
ScrollChrome (step 599) disabled the
bars themselves, ScrollBarStyle (669)
the bar style, ScrollIndicators (670)
the indicators, VerticalScrollbarPosition
(671) the bar position, FadingEdgeLength
(672) the fade length, ScrollBarSize
(673) the bar size, ScrollbarFading
(674) fading itself, and
ScrollBarFadeDuration (675) the fade
duration — none covered the delay
before the fade.

## The fix

`lockDownScrollBarDefaultDelayBeforeFade`
in `AndroidMediaDecoderSource.kt` pins
`setScrollBarDefaultDelayBeforeFade(0)`
at creation. It runs on the standing
page (before JavaScript is enabled,
after `lockDownScrollBarFadeDuration`)
and the throwaway new-window
transport, like the steps 591-675
lockdowns. The page's own rendering
is untouched.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied delay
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

Harness section 730, 8 checks, 8138
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 729 adjacency moved to the
step-676 call that now follows the
scroll bar fade duration pin. Whole
`verify.sh`: section 730 all 8 PASS,
no FAIL anywhere, Android compile
passed; native 127, NDK gone.
