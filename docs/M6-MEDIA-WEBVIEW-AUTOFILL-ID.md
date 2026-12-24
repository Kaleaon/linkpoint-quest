# M6 step 764 — media WebViews pin autofill id null

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `9e26ded7deef0a75e80b9c3263b750c16d0286c6`
(local `d64f7b8202f5e73dcc90b9826e0869a2461dbfd4`,
tree `3a377c86725a13e4fb2271ae1e5860901955bd8b`
verified local = remote).

## The gap

Autofill id was unset anywhere in the
media source, so nothing refused a
preset autofill identity the wearer
never chose. The fits-system-windows
pin (step 763) and the autofill
importance pin did not cover it.
`setAutofillId` confirmed in the
android-34 android.jar via javap.

## The fix

`lockDownAutofillId` in
`AndroidMediaDecoderSource.kt` pins it
null (the platform default) at
creation. It runs on the standing page
(before JavaScript is enabled, after
`lockDownFitsSystemWindows`) and the
throwaway new-window transport, like
the steps 591-763 lockdowns.

Shell-owned only; no trunk change, so
no SEAM entry is owed.

## Safe, left

- The page's own content: left standing
  deliberately (this pin only refuses a
  preset autofill identity for the
  container).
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

Harness section 818, 8 checks, 8842
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 817 adjacency moved to the
step-764 call that now follows the
fits-system-windows pin.
Verify whole `verify.sh` — section
818 PASS (all 8), harness PASS (no
FAIL), Android compile passed, native
127 (NDK gone).
