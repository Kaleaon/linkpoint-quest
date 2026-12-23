# M6 step 694 — media WebViews pin prefer keep clear

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `921bfc79dce9f37948d81649d17ae0857fb668b2`
(local `2c36943d5f7f8cb4c5d06eefca46cfb0a3ca8977`,
tree `dc7d12c672f368b48c410bfa1704be1b7d3e90ed`
verified local = remote).

## The gap

Prefer-keep-clear was unset anywhere in
the media source, so a theme or platform
style setting
`android:preferKeepClearOnScreen`
could ask the system to keep floating
windows clear of the container in a way
the wearer never chose. The autofill
hints pin (step 693) did not cover it.

## The fix

`lockDownPreferKeepClear` in
`AndroidMediaDecoderSource.kt` pins it
off, the platform default, at creation
(API 33+; older runtimes have no such
switch, guarded like the handwriting
pin). It runs on the standing page
(before JavaScript is enabled, after
`lockDownAutofillHints`) and the
throwaway new-window transport, like
the steps 591-693 lockdowns. The page's
own rendering is untouched.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied
  keep-clear request on the container).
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

Harness section 748, 8 checks, 8282
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 747 adjacency moved to the
step-694 call that now follows the
autofill hints pin; the darkening and
handwriting TIRAMISU-count checks moved
2 to 3 for the new API guard. Whole
`verify.sh`: section 748 all 8 PASS,
no FAIL on the rerun (first run hit one
unrelated connect timing failure plus
the two count checks) — harness PASS,
Android compile passed; native 127,
NDK gone.
