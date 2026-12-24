# M6 step 773 — media WebViews pin default text encoding to platform default

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `e3b808000845d2559cf61276e5e78c4508502142`
(local `07cc559a3af41e5014e17ddee339476ee8b32a06`,
tree `a0495bac72eac554a9bf1fec8e7c3e21c40aed1f`
verified local = remote).

## The gap

Default text encoding was unset anywhere
in the media source, so nothing refused a
preset text encoding the wearer never
chose. The smooth transition pin (step
772) and the user-agent pin did not cover
it. `setDefaultTextEncodingName`
confirmed in the android-34 android.jar
via javap.

## The fix

`lockDownDefaultTextEncodingName` in
`AndroidMediaDecoderSource.kt` pins it to
null (the platform default) at creation.
It runs on the standing page (before
JavaScript is enabled, after
`lockDownEnableSmoothTransition`) and the
throwaway new-window transport, like the
steps 591-772 lockdowns.

Shell-owned only; no trunk change, so
no SEAM entry is owed.

## Safe, left

- The page's own content: left standing
  deliberately (this pin only refuses a
  preset text encoding for the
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

Harness section 827, 8 checks, 8914
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 826 adjacency moved to the
step-773 call that now follows the
smooth transition pin.
Verify whole `verify.sh` — section 827
PASS (all 8), harness PASS (no FAIL),
Android compile passed, native 127
(NDK gone).
