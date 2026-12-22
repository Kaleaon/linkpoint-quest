# M6 step 677 — media WebViews pin vertical scrollbar thumb drawable

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `5f388f84105f4d1c6ddea545e28e1038074129e8`
(local `3027016ac703b079fe086b8ca5071fad55f3255e`,
tree `1c454984531a42832930c9f7a58445eb923114a8`
verified local = remote).

## The gap

Vertical scrollbar thumb drawable was
unset anywhere in the media source, so
a theme or platform style setting
`android:scrollbarThumbVertical` could
draw a thumb over the media page edge
the wearer never chose. ScrollChrome
(step 599) disabled the bars
themselves, ScrollBarStyle (669) the
bar style, ScrollIndicators (670) the
indicators, VerticalScrollbarPosition
(671) the bar position, FadingEdgeLength
(672) the fade length, ScrollBarSize
(673) the bar size, ScrollbarFading
(674) fading itself, ScrollBarFadeDuration
(675) the fade duration, and
ScrollBarDefaultDelayBeforeFade (676)
the delay before the fade — none
covered the thumb drawable.

## The fix

`lockDownVerticalScrollbarThumbDrawable`
in `AndroidMediaDecoderSource.kt` pins
`setVerticalScrollbarThumbDrawable(null)`
at creation. It runs on the standing
page (before JavaScript is enabled,
after
`lockDownScrollBarDefaultDelayBeforeFade`)
and the throwaway new-window
transport, like the steps 591-676
lockdowns. The setter is API 29, the
app's minSdk, so no guard is needed.
The page's own rendering is untouched.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied thumb
  drawable on the container).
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

Harness section 731, 8 checks, 8146
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 730 adjacency moved to the
step-677 call that now follows the
scroll bar default delay pin. Whole
`verify.sh`: first run section 731
all 8 PASS with one unrelated GetMesh
timing failure, second run harness
PASS, no FAIL anywhere, Android
compile passed; native 127, NDK gone.
