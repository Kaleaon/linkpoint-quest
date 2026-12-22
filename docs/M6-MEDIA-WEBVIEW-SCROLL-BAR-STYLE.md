# M6 step 669 — media WebViews pin scroll bar style

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `438bc682a6259d372bd8a4dd90f7448c6ccb3c16`
(local `21fbdd0afc94381db3213f38e29065ff1f9cfe3a`,
tree `687c4592433967691297ef2def8c1b7dd6530fee`
verified local = remote). Found written
but unlanded from the prior run; this
run verified and landed it.

## The gap

Scroll bar style was unset anywhere in
the media source, so a theme or platform
style setting `android:scrollbars`
could move the media container's scroll
bars outside the page or inset them,
changing the page's laid-out width.

## The fix

`lockDownScrollBarStyle` in
`AndroidMediaDecoderSource.kt` pins
the style to
`View.SCROLLBARS_INSIDE_OVERLAY`
(the platform default) at creation. It
runs on the standing page (before
JavaScript is enabled, after
`lockDownLayerType`) and the
throwaway new-window transport, like
the steps 591-668 lockdowns. Bars
overlay inside as authored; the
page's own rendering is untouched.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied scroll
  bar style on the container).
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

Harness section 723, 8 checks, 8082
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 722 adjacency moved to the
step-669 call that now follows the
layer-type pin. Whole
`verify.sh`: harness PASS (section 723
all 8, no FAIL) and the Android
compile passed; native 127, NDK gone.
