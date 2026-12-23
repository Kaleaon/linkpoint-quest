# M6 step 718 — media WebViews pin handwriting-delegate mark off

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `f13c64884b040f59b0c74240d043b590fde24fb1`
(local `a94fa28be86e2290a2836a42b6c8978cfa2cf15e`,
tree `7c37505ae366f4b21e195a09bccc525b1e12b65d`
verified local = remote).

## The gap

Handwriting-delegate mark was unset
anywhere in the media source, so a
theme or platform style setting
`android:isHandwritingDelegate`
could mark the container as a stylus
handwriting delegate in a way the
wearer never chose.
The allowed-delegate-package pin
(step 717) and the auto-handwriting
pin (step 615) did not cover it.

## The fix

`lockDownIsHandwritingDelegate`
in `AndroidMediaDecoderSource.kt`
pins it at creation off,
the platform default (API 34+; older
runtimes have no such mark). It
runs on the standing page (before
JavaScript is enabled, after
`lockDownAllowedHandwritingDelegatePackage`)
and the throwaway new-window
transport, like the steps 591-717
lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own handwriting input:
  left standing deliberately (this
  pin only refuses a theme-supplied
  delegate mark for the container).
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

Harness section 772, 8 checks, 8474
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 771 adjacency moved to the
step-718 call that now follows the
allowed-delegate-package pin, and
the sections 770/771 API-34 guard
counts rose to five.
Verify: first whole `verify.sh` —
section 772 all 8 PASS, section 770
guard count stale and one unrelated
timing failure (GetMesh fallback);
guard count fixed, rerun whole —
harness PASS, Android compile passed;
native 127, NDK gone.
