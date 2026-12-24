# M6 step 774 — media WebViews pin plugin state off

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `e1e938f38af14868291ebb78757dbb03dd3b5006`
(local `822d5d78f0d56b7bf4a0dc073dd5210dd9f7c3d0`,
tree `848af712b1f04e16a4d8d856c5ecd71412b1e373`
verified local = remote).

## The gap

Plugin state was unset anywhere in the
media source, so nothing refused preset
plugin enablement the wearer never
chose. The default text encoding pin
(step 773) and the script pins did not
cover it. `setPluginState` and
`WebSettings.PluginState.OFF` confirmed
in the android-34 android.jar via
javap.

## The fix

`lockDownPluginState` in
`AndroidMediaDecoderSource.kt` pins it
OFF (the platform default) at creation.
It runs on the standing page (before
JavaScript is enabled, after
`lockDownDefaultTextEncodingName`) and
the throwaway new-window transport,
like the steps 591-773 lockdowns. The
deprecated setter carries the same
`@Suppress("DEPRECATION")` the smooth
transition pin uses.

Shell-owned only; no trunk change, so
no SEAM entry is owed.

## Safe, left

- The page's own content: left standing
  deliberately (this pin only refuses
  preset plugin enablement for the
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

Harness section 828, 8 checks, 8922
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 827 adjacency moved to the
step-774 call that now follows the
default text encoding pin.
Verify whole `verify.sh` — section 828
PASS (all 8), harness PASS (no FAIL),
Android compile passed, native 127
(NDK gone).
