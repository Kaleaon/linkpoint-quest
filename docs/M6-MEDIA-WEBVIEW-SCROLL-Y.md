# M6 step 696 — media WebViews pin scroll y

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `cb608fba96c59b0a176b10c4b8273ac9f66d3c9c`
(local `73e66443760cdb446641846e5d7821daa635242a`,
tree `a9b30798d033d66170ef030fbd77e7f24fbcc08d`
verified local = remote).

## The gap

Vertical scroll offset was unset
anywhere in the media source, so a
theme or platform style setting
`android:scrollY` could shift the
container's content vertically in a
way the wearer never chose. The
scroll-x pin (step 695) did not
cover it.

## The fix

`lockDownScrollY` in
`AndroidMediaDecoderSource.kt` pins it
to 0, the platform default, at
creation. It runs on the standing page
(before JavaScript is enabled, after
`lockDownScrollX`) and the
throwaway new-window transport, like
the steps 591-695 lockdowns. The page's
own scrolling after creation is
untouched.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied
  vertical offset on the container).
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

Harness section 750, 8 checks, 8298
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 749 adjacency moved to the
step-696 call that now follows the
scroll-x pin. Whole
`verify.sh`: section 750 all 8 PASS,
no FAIL — harness PASS, Android
compile passed; native 127, NDK gone.
