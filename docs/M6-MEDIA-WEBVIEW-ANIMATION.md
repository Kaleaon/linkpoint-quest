# M6 step 755 — media WebViews pin animation to none

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `5214965076651851dd29d9abc65cd95e5f914c8e`
(local `da78132eb9879aee75dc34c2dfb289d9238093e8`,
tree `bb3afa8218bf4c9915a403226b7f3fab5b9e36e7`
verified local = remote).

## The gap

The animation was unset anywhere
in the media source, so nothing
refused a preset view animation
wearer never chose. The certificate
pin (step 754) and the
animation-matrix pin (step 750) did
not cover it. `setAnimation`
confirmed in the android-34
android.jar via javap.

## The fix

`lockDownAnimation` in
`AndroidMediaDecoderSource.kt` pins
it to none (the platform default)
at creation. It runs on the standing
page (before JavaScript is enabled,
after `lockDownCertificate`) and
the throwaway new-window transport,
like the steps 591-754 lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own content: left
  standing deliberately (this pin only
  refuses a preset view animation for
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

Harness section 809, 8 checks, 8770
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 808 adjacency moved to the
step-755 call that now follows the
certificate pin.
Verify whole `verify.sh` — section
809 PASS (all 8), harness PASS (no
FAIL), Android compile passed,
native 127 (NDK gone).
