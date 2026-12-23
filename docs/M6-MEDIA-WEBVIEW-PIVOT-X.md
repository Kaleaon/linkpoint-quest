# M6 step 697 — media WebViews pin pivot x

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `91f7e71101e8ef12a0b7a45e738c77ac3148ca5e`
(local `fff3231afec4b8b591326ebb9baa0cccf45611db`,
tree `06782a9be7a3250c865caadeefb4bca7e62d7e89`
verified local = remote).

## The gap

Horizontal transform pivot was unset
anywhere in the media source, so a
theme or platform style setting
`android:transformPivotX` could choose
a rotation/scale centre the wearer
never chose. The scroll-y pin (step
696) and the identity transform pin
did not cover it.

## The fix

`lockDownPivotX` in
`AndroidMediaDecoderSource.kt` pins it
to 0 at creation (the container
transform is identity, so the pivot
cannot move the face). It runs on the
standing page (before JavaScript is
enabled, after `lockDownScrollY`) and
the throwaway new-window transport,
like the steps 591-696 lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied pivot
  on the container).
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

Harness section 751, 8 checks, 8306
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 750 adjacency moved to the
step-697 call that now follows the
scroll-y pin. Whole
`verify.sh`: section 751 all 8 PASS,
no FAIL — harness PASS, Android
compile passed; native 127, NDK gone.
