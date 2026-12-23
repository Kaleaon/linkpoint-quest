# M6 step 695 — media WebViews pin scroll x

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `b497726ec1c922786adb4b6de269df9ada4ea957`
(local `40625ea44658c4350d5aa11d72ae2d9ba062b427`,
tree `21f076721bf58868b63574023ff53883c45d0d54`
verified local = remote).

## The gap

Horizontal scroll offset was unset
anywhere in the media source, so a
theme or platform style setting
`android:scrollX` could shift the
container's content sideways in a way
the wearer never chose. The
prefer-keep-clear pin (step 694) did
not cover it.

## The fix

`lockDownScrollX` in
`AndroidMediaDecoderSource.kt` pins it
to 0, the platform default, at
creation. It runs on the standing page
(before JavaScript is enabled, after
`lockDownPreferKeepClear`) and the
throwaway new-window transport, like
the steps 591-694 lockdowns. The page's
own scrolling after creation is
untouched.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied
  horizontal offset on the container).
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

Harness section 749, 8 checks, 8290
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 748 adjacency moved to the
step-695 call that now follows the
prefer-keep-clear pin. Whole
`verify.sh`: section 749 all 8 PASS,
no FAIL — harness PASS, Android
compile passed; native 127, NDK gone.
