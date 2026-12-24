# M6 step 766 — media WebViews pin loads-images-automatically on

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `7cb92f321065561cc15c0fb8cea7076d1edec700`
(local `b1ccff8e1af20e8d88f33aa17b1d780674a05dbe`,
tree `caad4b3651a3b628b5eda1788bcd42bc5d468ad7`
verified local = remote).

## The gap

Loads-images-automatically was unset
anywhere in the media source, so nothing
refused a preset image-loading behaviour
the wearer never chose. The
need-initial-focus pin (step 765) and
the network pins did not cover it.
`setLoadsImagesAutomatically` confirmed
in the android-34 android.jar via javap.

## The fix

`lockDownLoadsImagesAutomatically` in
`AndroidMediaDecoderSource.kt` pins it
on (the platform default) at creation.
It runs on the standing page (before
JavaScript is enabled, after
`lockDownNeedInitialFocus`) and the
throwaway new-window transport, like
the steps 591-765 lockdowns.

Shell-owned only; no trunk change, so
no SEAM entry is owed.

## Safe, left

- The page's own content: left standing
  deliberately (this pin only refuses a
  preset image-loading behaviour for the
  container; media pages keep loading
  their images as before).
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

Harness section 820, 8 checks, 8858
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 819 adjacency moved to the
step-766 call that now follows the
need-initial-focus pin.
Verify whole `verify.sh` — section
820 PASS (all 8), harness PASS (no
FAIL), Android compile passed, native
127 (NDK gone).
