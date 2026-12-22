# M6 step 680 — media WebViews pin horizontal scrollbar track drawable

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `ff98bb9587c56e94316a550064836277edfdcf72`
(local `5da2c977d13ebb63d1296e7e1ac6263d9e6bf8c2`,
tree `374b9e80f45d52bd0b9b434dd161c6e4dd3e67d3`
verified local = remote).

## The gap

Horizontal scrollbar track drawable was
unset anywhere in the media source, so
a theme or platform style setting
`android:scrollbarTrackHorizontal` could
draw a track over the media page edge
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
the delay before the fade,
VerticalScrollbarThumbDrawable (677)
the vertical thumb,
HorizontalScrollbarThumbDrawable (678)
the horizontal thumb, and
VerticalScrollbarTrackDrawable (679)
the vertical track — none covered
the horizontal track drawable.

## The fix

`lockDownHorizontalScrollbarTrackDrawable`
in `AndroidMediaDecoderSource.kt` pins
`setHorizontalScrollbarTrackDrawable(null)`
at creation. It runs on the standing
page (before JavaScript is enabled,
after
`lockDownVerticalScrollbarTrackDrawable`)
and the throwaway new-window
transport, like the steps 591-679
lockdowns. The setter is API 29, the
app's minSdk, so no guard is needed.
The page's own rendering is untouched.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied track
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

Harness section 734, 8 checks, 8170
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 733 adjacency moved to the
step-680 call that now follows the
vertical track pin. Whole
`verify.sh`: section 734 all 8
PASS, harness PASS, Android
compile passed;
native 127, NDK gone.
