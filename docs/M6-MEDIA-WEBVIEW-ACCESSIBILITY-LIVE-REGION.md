# M6 step 649 — media WebViews pin accessibility live region

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `690cbf4e3e4ec59ef183c481a1409b88d92235cf`
(local `b5fdfdccb42c55da0e5ce9d661a32d26512ed55c`,
tree `0af47aed8ded04f8263bb8ba31a4c65cf463083e`
verified local = remote).

## The gap

Accessibility live region was unset
anywhere in the media source, so a
theme or platform style setting
`android:accessibilityLiveRegion` to
polite or assertive could make an
accessibility service announce
container changes over the page's own
live regions.

## The fix

`lockDownAccessibilityLiveRegion` in
`AndroidMediaDecoderSource.kt` pins
`accessibilityLiveRegion` to
`View.ACCESSIBILITY_LIVE_REGION_NONE`
(the platform default) at creation.
It runs on the standing page (before
JavaScript is enabled) and the
throwaway new-window transport, like
the steps 591-648 lockdowns. The
page's own live regions stay announced
by accessibility services as before.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied live
  region on the container).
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
- Text autosizing / layout algorithm
  and initial-focus semantics: both
  could change how authored pages lay
  out or how the VR keyboard's
  `requestFocus` lands in a field;
  a later survey's / Joe's call, not
  a chrome pin.

## Verification

Harness section 703, 8 checks, 7922
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 702's adjacency checks moved
to the step-649 call that now follows
the accessibility-pane-title pin.
Whole `verify.sh`: harness PASS
(section 703 all 8) and the Android
compile passed; native 127, NDK gone.
