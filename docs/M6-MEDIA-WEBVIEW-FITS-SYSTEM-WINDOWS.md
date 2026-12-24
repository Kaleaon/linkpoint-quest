# M6 step 763 — media WebViews pin fits-system-windows off

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `0b8a101de3389ae5fe13a6cdf1520faed7f5cbc3`
(local `79214e09a66a0c4eae349e0a43154cc30e2d0376`,
tree `1e737a97581e66399c0fef58c5908289f1908291`
verified local = remote).

## The gap

Fits-system-windows was unset
anywhere in the media source, so
nothing refused a preset
system-window insets fitting the
wearer never chose. The system UI
visibility pin (step 762) and the
window-insets listener pin did not
cover it. `setFitsSystemWindows`
confirmed in the android-34
android.jar via javap.

## The fix

`lockDownFitsSystemWindows` in
`AndroidMediaDecoderSource.kt` pins
it off (the platform default) at
creation. It runs on the standing
page (before JavaScript is enabled,
after `lockDownSystemUiVisibility`)
and the throwaway new-window
transport, like the steps 591-762
lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own content: left
  standing deliberately (this pin only
  refuses preset system-window insets
  fitting for the container).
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

Harness section 817, 8 checks, 8834
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 816 adjacency moved to the
step-763 call that now follows the
system UI visibility pin.
Verify whole `verify.sh` — section
817 PASS (all 8), harness PASS (no
FAIL), Android compile passed, native
127 (NDK gone).
