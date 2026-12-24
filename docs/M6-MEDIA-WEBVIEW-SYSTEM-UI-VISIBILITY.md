# M6 step 762 — media WebViews pin system UI visibility zero

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `5a5a25057058b0df6d4e51e03c40194f4cad3537`
(local `9624fb112bb1e60220437f034697764c1fc9a14a`,
tree `c7ac28baf80eae8e97a5df6785a00c2678907250`
verified local = remote).

## The gap

System UI visibility was unset
anywhere in the media source, so
nothing refused preset system-UI
flags the wearer never chose. The
transition visibility pin (step 761)
and the system-UI listener pin did not
cover it. `setSystemUiVisibility`
confirmed in the android-34
android.jar via javap (deprecated,
warning only; suppressed at the call).

## The fix

`lockDownSystemUiVisibility` in
`AndroidMediaDecoderSource.kt` pins
it to `0` (the platform default) at
creation. It runs on the standing
page (before JavaScript is enabled,
after `lockDownTransitionVisibility`)
and the throwaway new-window
transport, like the steps 591-761
lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own content: left
  standing deliberately (this pin only
  refuses preset system-UI flags for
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

Harness section 816, 8 checks, 8826
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 815 adjacency moved to the
step-762 call that now follows the
transition visibility pin.
Verify whole `verify.sh` — section
816 PASS (all 8), harness PASS (no
FAIL), Android compile passed, native
127 (NDK gone).
