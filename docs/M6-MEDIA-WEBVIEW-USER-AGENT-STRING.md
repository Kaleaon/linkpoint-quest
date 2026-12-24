# M6 step 770 — media WebViews pin user-agent string to platform default

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `0c7e2974a7a65a98acdf6ca543125945ea9cb358`
(local `6f60d54f8e820ed6d1ea812f5291a80e8aee1f44`,
tree `d62f76c1831c0f4735cc15e7784f53462b9f51aa`
verified local = remote).

## The gap

User-agent string was unset anywhere in
the media source, so nothing refused a
preset user-agent identity the wearer
never chose. The allow-universal-access-
from-file-URLs pin (step 769) and the
network pins did not cover it.
`setUserAgentString` confirmed in the
android-34 android.jar via javap.

## The fix

`lockDownUserAgentString` in
`AndroidMediaDecoderSource.kt` pins it
to null (the platform default) at
creation. It runs on the standing page
(before JavaScript is enabled, after
`lockDownAllowUniversalAccessFromFileURLs`)
and the throwaway new-window transport,
like the steps 591-769 lockdowns.

Shell-owned only; no trunk change, so
no SEAM entry is owed.

## Safe, left

- The page's own content: left standing
  deliberately (this pin only refuses a
  preset user-agent identity for the
  container; media pages keep loading
  as before).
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
- Text autosizing / layout algorithm /
  font families and sizes: could change
  how authored pages lay out; a later
  survey's / Joe's call, not a chrome
  pin.

## Verification

Harness section 824, 8 checks, 8890
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 823 adjacency moved to the
step-770 call that now follows the
allow-universal-access-from-file-URLs
pin.
Verify whole `verify.sh` — first run
section 824 PASS (all 8) with one
unrelated failure (`connect falls back
to GetMesh when GetMesh2 is absent`);
rerun harness PASS (no FAIL), Android
compile passed, native 127 (NDK gone).
