# M6 step 673 — media WebViews pin scroll bar size

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `e2fae90db781628a535165ae7da6865ff74592de`
(local `69d9d530dd03d41d9dcffd1b8deeddf175a93d31`,
tree `90265eaeb8de5d1efa48b53948d3f5cd658b37dc`
verified local = remote).

## The gap

The scroll bar size was unset
anywhere in the media source, so a
theme or platform style setting
`android:scrollbarSize` could size a
bar over the media page edge the
wearer never chose. ScrollChrome
(step 599) disabled the bars
themselves, ScrollBarStyle (669) the
bar style, ScrollIndicators (670) the
indicators, VerticalScrollbarPosition
(671) the bar position, and
FadingEdgeLength (672) the fade
length — none covered the bar size.

## The fix

`lockDownScrollBarSize` in
`AndroidMediaDecoderSource.kt` pins
`setScrollBarSize(0)` at creation.
It runs on the standing page (before
JavaScript is enabled, after
`lockDownFadingEdgeLength`) and the
throwaway new-window transport, like
the steps 591-672 lockdowns. The
page's own rendering is untouched.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied bar
  size on the container).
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

Harness section 727, 8 checks, 8114
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 726 adjacency moved to the
step-673 call that now follows the
fading-edge-length pin. Whole
`verify.sh`: harness PASS (section
727 all 8, no FAIL) and the Android
compile passed; native 127, NDK gone.
