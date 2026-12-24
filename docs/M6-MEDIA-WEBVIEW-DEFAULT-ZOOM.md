# M6 step 776 — media WebViews pin default zoom to platform default

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `5d79c05b023755e97995c7220693c762e2b1eae8`
(local `1c6e8c1586f0e96fd29681dcb896dc7bee55c92e`,
tree `47d5924d199efb710a73f4d15afd0d93b4e564be`
verified local = remote).

## The gap

Default zoom was unset anywhere in the
media source, so nothing refused a
preset default zoom the wearer never
chose. The text zoom pin
(step 775) and the zoom pins did not
cover it. `setDefaultZoom` /
`ZoomDensity.MEDIUM` confirmed
in the android-34 android.jar via
javap; 0 existing hits in the source.

## The fix

`lockDownDefaultZoom` in
`AndroidMediaDecoderSource.kt` pins it
to MEDIUM (the platform default) at
creation. It runs on the standing page
(before JavaScript is enabled, after
`lockDownTextZoom`) and
the throwaway new-window transport,
like the steps 591-775 lockdowns.

Shell-owned only; no trunk change, so
no SEAM entry is owed.

## Safe, left

- The page's own content: left standing
  deliberately (this pin only refuses
  a preset default zoom for the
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

Harness section 830, 8 checks, 8938
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 829 adjacency moved to the
step-776 call that now follows the
text zoom pin.
Verify whole `verify.sh` — section 830
PASS (all 8), harness PASS (no FAIL),
Android compile passed, native 127
(NDK gone).
