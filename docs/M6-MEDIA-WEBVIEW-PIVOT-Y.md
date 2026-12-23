# M6 step 698 — media WebViews pin pivot y

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `27a0ea5e97bbac09a830e961da1c5381949754a5`
(local `03d054d22dde4cce152dc941e8632d299501bc6b`,
tree `b29af825672cc4b923b238a1b953c9742d5f20ab`
verified local = remote).

## The gap

Vertical transform pivot was unset
anywhere in the media source, so a
theme or platform style setting
`android:transformPivotY` could choose
a rotation/scale centre the wearer
never chose. The pivot-x pin (step
697) and the identity transform pin
did not cover it.

## The fix

`lockDownPivotY` in
`AndroidMediaDecoderSource.kt` pins it
to 0 at creation (the container
transform is identity, so the pivot
cannot move the face). It runs on the
standing page (before JavaScript is
enabled, after `lockDownPivotX`) and
the throwaway new-window transport,
like the steps 591-697 lockdowns.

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

Harness section 752, 8 checks, 8314
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 751 adjacency moved to the
step-698 call that now follows the
pivot-x pin. First whole
`verify.sh` was SIGTERM-interrupted
during Android compile after section
752 passed; second whole run: section
752 all 8 PASS, no FAIL — harness
PASS, Android compile passed; native
127, NDK gone.
