# M6 step 709 — media WebViews pin camera distance

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `3c068d3dc27e5f45cb0e0f3ebdd280a72c7fd72e`
(local `a13ba99b398599f0dd744bcaf3aa24e57521b6ef`,
tree `c46011dcecfe0a6bb87a97ce80d8f7d9a7529d7e`
verified local = remote).

## The gap

Camera distance was
unset anywhere in the media source,
so a theme or platform style setting
`android:cameraDistance`
could choose the container's
3D transform perspective in a way the
wearer never chose. The always drawn
with cache pin
(step 708) did not
cover it.

(First candidate this run, children
drawing order, was rejected: its
setter is protected in
`android.view.ViewGroup`, caught by
the Android compile; replaced with
camera distance.)

## The fix

`lockDownCameraDistance`
in `AndroidMediaDecoderSource.kt`
pins it at creation to
1280 density units
(`1280f * density`). It runs on
the standing page (before JavaScript
is enabled, after
`lockDownAlwaysDrawnWithCache`) and
the throwaway new-window transport,
like the steps 591-708 lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied
  camera-distance setting on
  the container).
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

Harness section 763, 8 checks, 8402
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 762 adjacency moved to the
step-709 call that now follows the
always drawn with cache
pin. Whole
`verify.sh` — section 763 all 8 PASS,
no FAIL, harness PASS, Android
compile passed; native 127, NDK gone.
