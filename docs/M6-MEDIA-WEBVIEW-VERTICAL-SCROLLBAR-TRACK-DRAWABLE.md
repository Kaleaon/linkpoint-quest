# M6 step 679 — media WebViews pin vertical scrollbar track drawable

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `bf8c5da57d3e44303b506d60d8b410f53c29b76b`
(local `4fe743e2a8e6f5ab3e3fff77dbb70f3683da5490`,
tree `cb7d54661e8ef6de78fd665a37aada7ce2d0b0e6`
verified local = remote).

## The gap

Vertical scrollbar track drawable was
unset anywhere in the media source, so
a theme or platform style setting
`android:scrollbarTrackVertical` could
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
the vertical thumb, and
HorizontalScrollbarThumbDrawable (678)
the horizontal thumb — none covered
the vertical track drawable.

## The fix

`lockDownVerticalScrollbarTrackDrawable`
in `AndroidMediaDecoderSource.kt` pins
`setVerticalScrollbarTrackDrawable(null)`
at creation. It runs on the standing
page (before JavaScript is enabled,
after
`lockDownHorizontalScrollbarThumbDrawable`)
and the throwaway new-window
transport, like the steps 591-678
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

Harness section 733, 8 checks, 8162
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 732 adjacency moved to the
step-679 call that now follows the
horizontal thumb pin. Whole
`verify.sh`: section 733 all 8
PASS, harness PASS, Android
compile passed;
native 127, NDK gone.
