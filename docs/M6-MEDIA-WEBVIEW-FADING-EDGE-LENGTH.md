# M6 step 672 — media WebViews pin fading edge length

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `589c867565e2c257d6fd7e70ead191e73f5701a4`
(local `fec422a6aa575a4924c3afef605ee3d76d96dd4c`,
tree `d6810171f50b467edd2ef8f43b8d8668af65fa9d`
verified local = remote).

## The gap

The fading edge length was unset
anywhere in the media source, so a
theme or platform style setting
`android:fadingEdgeLength` could size
a fade over the media page edges the
wearer never chose. FadingEdges
(step 610) disabled the fades
themselves, ScrollChrome (599) the
bars, ScrollBarStyle (669) the bar
style, ScrollIndicators (670) the
indicators, and VerticalScrollbarPosition
(671) the bar position — none covered
the fade length.

## The fix

`lockDownFadingEdgeLength` in
`AndroidMediaDecoderSource.kt` pins
`setFadingEdgeLength(0)` at creation.
It runs on the standing page (before
JavaScript is enabled, after
`lockDownVerticalScrollbarPosition`)
and the throwaway new-window
transport, like the steps 591-671
lockdowns. The page's own rendering
is untouched. (`fadingEdgeLength`
has no Kotlin synthetic property;
the Android compile caught the
property form, the setter is used.)

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied fade
  length on the container).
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

Harness section 726, 8 checks, 8106
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 725 adjacency moved to the
step-672 call that now follows the
scrollbar-position pin. Whole
`verify.sh`: first run section 726
all 8 with one unrelated timing
failure (GetMesh fallback), second
run caught the property-form compile
error, third SIGTERM-interrupted
mid-harness, final run harness PASS
(section 726 all 8, no FAIL) and the
Android compile passed; native 127,
NDK gone.
