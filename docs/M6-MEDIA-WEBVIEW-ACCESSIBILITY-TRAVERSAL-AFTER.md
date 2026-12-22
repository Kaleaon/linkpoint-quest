# M6 step 651 — media WebViews pin accessibility traversal after

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `0d11366461265173beba77921698c38ddb408913`
(local `cb262d111dd66407eeb48c4e5439fee530216fdf`,
tree `723e433a26613c1057c6d09d1a56462c4485ba9e`
verified local = remote).

## The gap

Accessibility traversal after was
unset anywhere in the media source, so
a theme or platform style setting
`android:accessibilityTraversalAfter`
could reorder accessibility traversal
around the media container behind the
page's own order.

## The fix

`lockDownAccessibilityTraversalAfter` in
`AndroidMediaDecoderSource.kt` pins
`accessibilityTraversalAfter` to
`View.NO_ID` (the platform default) at
creation. It runs on the standing page
(before JavaScript is enabled) and the
throwaway new-window transport, like
the steps 591-650 lockdowns. The
page's own traversal order stays as
authored.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied
  traversal-after on the container).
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

Harness section 705, 8 checks, 7938
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 704's adjacency checks moved
to the step-651 call that now follows
the traversal-before pin.
Whole `verify.sh`: harness PASS
(section 705 all 8) and the Android
compile passed; native 127, NDK gone.
This run recovered an interrupted
prior run's uncommitted step-651 work
and re-verified it before landing.
