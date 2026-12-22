# M6 step 678 — media WebViews pin horizontal scrollbar thumb drawable

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `788cccad9b7c964677dd0a05ac922c2da14f65e5`
(local `63042000c594e1586d83ae1cc14e37f0dc6c082a`,
tree `cf0b5492284987d88a80e643e13a7d0eeb1f4ea1`
verified local = remote).

## The gap

Horizontal scrollbar thumb drawable was
unset anywhere in the media source, so
a theme or platform style setting
`android:scrollbarThumbHorizontal` could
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
the delay before the fade, and
VerticalScrollbarThumbDrawable (677)
the vertical thumb — none covered
the horizontal thumb drawable.

## The fix

`lockDownHorizontalScrollbarThumbDrawable`
in `AndroidMediaDecoderSource.kt` pins
`setHorizontalScrollbarThumbDrawable(null)`
at creation. It runs on the standing
page (before JavaScript is enabled,
after
`lockDownVerticalScrollbarThumbDrawable`)
and the throwaway new-window
transport, like the steps 591-677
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

Harness section 732, 8 checks, 8154
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 731 adjacency moved to the
step-678 call that now follows the
vertical thumb pin. Whole
`verify.sh` (first attempt cut by a
runtime restart, rerun whole):
section 732 all 8 PASS, harness
PASS, Android compile passed;
native 127, NDK gone.
