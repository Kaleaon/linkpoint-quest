# M6 step 675 — media WebViews pin scroll bar fade duration

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `9f4b79b4cd49f77c4183cd87d3278366a8a4bb5e`
(local `37d1887dfc02b751f8ff2373edbbb74d38b31b72`,
tree `14abe155f7fc6569398c87c4eedb5f63c3792f89`
verified local = remote).

## The gap

Scroll bar fade duration was unset
anywhere in the media source, so a
theme or platform style setting
`android:scrollbarFadeDuration` could
stretch a bar's fade over the media
page edge the wearer never chose.
ScrollChrome (step 599) disabled the
bars themselves, ScrollBarStyle (669)
the bar style, ScrollIndicators (670)
the indicators, VerticalScrollbarPosition
(671) the bar position, FadingEdgeLength
(672) the fade length, ScrollBarSize
(673) the bar size, and ScrollbarFading
(674) fading itself — none covered
the fade duration.

## The fix

`lockDownScrollBarFadeDuration` in
`AndroidMediaDecoderSource.kt` pins
`setScrollBarFadeDuration(0)` at
creation. It runs on the standing page
(before JavaScript is enabled, after
`lockDownScrollbarFading`) and the
throwaway new-window transport, like
the steps 591-674 lockdowns. The
page's own rendering is untouched.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied fade
  duration on the container).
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

Harness section 729, 8 checks, 8130
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 728 adjacency moved to the
step-675 call that now follows the
scrollbar-fading pin. Whole
`verify.sh`: section 729 all 8 PASS,
no FAIL anywhere, Android compile
passed; native 127, NDK gone.
