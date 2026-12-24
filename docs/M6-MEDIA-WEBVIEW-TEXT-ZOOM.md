# M6 step 775 — media WebViews pin text zoom to platform default

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `8910e059856d25b92d7bce99da0a65c6ba4eaa84`
(local `e93a9ef035ac2b8ec1026f258d291b470beac069`,
tree `e22b626bea48e097d57f633585b41c86b8d550e6`
verified local = remote).

## The gap

Text zoom was unset anywhere in the
media source, so nothing refused a
preset text zoom the wearer never
chose. The plugin state pin
(step 774) and the script pins did not
cover it. `setTextZoom` confirmed
in the android-34 android.jar via
javap; 0 existing hits in the source.

## The fix

`lockDownTextZoom` in
`AndroidMediaDecoderSource.kt` pins it
to 100 (the platform default) at
creation. It runs on the standing page
(before JavaScript is enabled, after
`lockDownPluginState`) and
the throwaway new-window transport,
like the steps 591-774 lockdowns.

Shell-owned only; no trunk change, so
no SEAM entry is owed.

## Safe, left

- The page's own content: left standing
  deliberately (this pin only refuses
  a preset text zoom for the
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

Harness section 829, 8 checks, 8930
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 828 adjacency moved to the
step-775 call that now follows the
plugin state pin.
Verify whole `verify.sh` — section 829
PASS (all 8), harness PASS (no FAIL),
Android compile passed, native 127
(NDK gone).
