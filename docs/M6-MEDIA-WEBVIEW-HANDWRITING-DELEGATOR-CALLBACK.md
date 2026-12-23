# M6 step 720 — media WebViews pin handwriting delegator callback to null

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `6bcd6cd084ab7a6644f8122d857c54ccdfa46b0e`
(local `241280607668b810ddd17c226837ebaa7f9adc4b`,
tree `623bea7cbe7ba8a180c05c77f6ec96a9b8d33888`
verified local = remote).

## The gap

Handwriting delegator callback was
unset anywhere in the media source,
so nothing refused a callback that
would notify a stylus handwriting
delegator the wearer never chose.
The allowed handwriting delegator
package pin (step 719) and the
auto-handwriting pin (step 615) did
not cover it. (First candidate
fitsSystemWindows was already pinned
inside the window-insets lockdown —
caught by survey, replaced.)

## The fix

`lockDownHandwritingDelegatorCallback`
in `AndroidMediaDecoderSource.kt`
pins it at creation to null,
the platform default (API 34+; older
runtimes have no such callback). It
runs on the standing page (before
JavaScript is enabled, after
`lockDownAllowedHandwritingDelegatorPackage`)
and the throwaway new-window
transport, like the steps 591-719
lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own handwriting input:
  left standing deliberately (this
  pin only refuses a delegator
  callback for the container).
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

Harness section 774, 8 checks, 8490
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 773 adjacency moved to the
step-720 call that now follows the
allowed-delegator-package pin, and
the sections 770/771/772/773 API-34
guard counts rose to seven.
Verify whole `verify.sh` — section
774 all 8 PASS, no FAIL, Android
compile passed; native 127, NDK gone.
