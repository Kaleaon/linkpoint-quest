# M6 step 754 — media WebViews pin certificate to none

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `f19a03fabd42cdd61d0ef948336ccd50ffc3869c`
(local `7e72a6e170928665c3033a58c935f985c37d0f35`,
tree `77664e8a96e9e36e2b209976ce1f525ec4476fef`
verified local = remote).

## The gap

The certificate was unset anywhere
in the media source, so nothing
refused a preset SSL certificate
wearer never chose. The initial
scale pin (step 753) did not cover
it. `setCertificate` confirmed in
the android-34 android.jar via
javap.

## The fix

`lockDownCertificate` in
`AndroidMediaDecoderSource.kt` pins
it to none (the platform default)
at creation. It runs on the standing
page (before JavaScript is enabled,
after `lockDownInitialScale`) and
the throwaway new-window transport,
like the steps 591-753 lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own content: left
  standing deliberately (this pin only
  refuses a preset SSL certificate for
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

Harness section 808, 8 checks, 8762
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 807 adjacency moved to the
step-754 call that now follows the
initial scale pin.
Verify whole `verify.sh` — section
808 PASS (all 8), harness PASS (no
FAIL), Android compile passed,
native 127 (NDK gone).
