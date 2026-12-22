# M6 step 668 — media WebViews pin layer type

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `b13b1a6e125e2c4cd25ccc5cb2e06d9470e819ae`
(local `f4043fc21ce2aea02e0e90b671de095d8d484fba`,
tree `ffa1184eacf143b097cab81646f6a82ed39380e7`
verified local = remote).

## The gap

Layer type was unset anywhere in the
media source, so a theme or platform
style setting `android:layerType`
could force the media container into
a software or hardware layer the
wearer never chose, changing how the
page composites.

## The fix

`lockDownLayerType` in
`AndroidMediaDecoderSource.kt` pins
the layer type to `View.LAYER_TYPE_NONE`
(the platform default) at creation. It
runs on the standing page (before
JavaScript is enabled, after
`lockDownStateDescription`) and the
throwaway new-window transport, like
the steps 591-667 lockdowns. No extra
layer is forced on the page; the
page's own rendering is untouched.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied layer
  type on the container).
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

Harness section 722, 8 checks, 8074
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 721 adjacency moved to the
step-668 call that now follows the
state-description pin. Whole
`verify.sh`: harness PASS (section 722
all 8, no FAIL) and the Android
compile passed; native 127, NDK gone.
