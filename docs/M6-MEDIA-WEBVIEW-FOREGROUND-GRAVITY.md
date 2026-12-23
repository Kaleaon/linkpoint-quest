# M6 step 710 — media WebViews pin foreground gravity

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `dae4ae1373dc1e8051969288d1657fff0887f3a6`
(local `3ed697afcad22b7bb6115eb5d9fc082fcf13068c`,
tree `c4f0bd14a4eaf210fa8382136305622828794638`
verified local = remote).

## The gap

Foreground gravity was
unset anywhere in the media source,
so a theme or platform style setting
`android:foregroundGravity`
could place the container's
foreground drawable in a way the
wearer never chose. The camera
distance pin
(step 709) and the foreground pin did
not cover it.

## The fix

`lockDownForegroundGravity`
in `AndroidMediaDecoderSource.kt`
pins it at creation to
`Gravity.FILL`, the platform default.
It runs on
the standing page (before JavaScript
is enabled, after
`lockDownCameraDistance`) and
the throwaway new-window transport,
like the steps 591-709 lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied
  foreground-gravity setting on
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

Harness section 764, 8 checks, 8410
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 763 adjacency moved to the
step-710 call that now follows the
camera distance
pin. Whole
`verify.sh` — section 764 all 8 PASS,
no FAIL, harness PASS, Android
compile passed; native 127, NDK gone.
First verify attempt was OOM-killed
during the harness compile under
concurrent load; the rerun completed.
