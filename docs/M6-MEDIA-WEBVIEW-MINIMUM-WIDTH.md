# M6 step 689 — media WebViews pin minimum width

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `8a4ced1f319a2558b11df57e69ef0a41d1a90f9c`
(local `20459d81954b2a5c0945a447fa1c777986ec74ef`,
tree `822cf331b4452f74d5a7854205368ee6f4910c64`
verified local = remote).

## The gap

Minimum width was unset anywhere in
the media source, so a theme or platform
style setting `android:minWidth` could
size the container wider than the face
the wearer never chose. The pointer
icon pin (step 688) covered only the
pointer.

## The fix

`lockDownMinimumWidth` in
`AndroidMediaDecoderSource.kt` pins
`minimumWidth` to 0, the platform
default, at creation.
It runs on the standing page (before
JavaScript is enabled, after
`lockDownPointerIcon`)
and the throwaway new-window transport,
like the steps 591-688 lockdowns. The
page's own rendering is untouched.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied minimum
  width on the container).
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

Harness section 743, 8 checks, 8242
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 742 adjacency moved to the
step-689 call that now follows the
pointer icon pin. Whole
`verify.sh`: section 743 all 8 PASS,
harness PASS, Android compile passed;
native 127, NDK gone. Two earlier runs
were SIGTERM-interrupted (harness
compile, then Android compile after
section 743 passed); the final whole
run completed to the native step.
