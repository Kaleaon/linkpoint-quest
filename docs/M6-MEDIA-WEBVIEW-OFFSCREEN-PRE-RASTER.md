# M6 step 768 — media WebViews pin offscreen-pre-raster off

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `d923fe57f300f247682e8136dfef7f925a744b26`
(local `7d8fa01b4fd1d5c50d55c8a4b10327e3564b560f`,
tree `4add38af37d43b20f69aa04fe8af6b23c6080d6e`
verified local = remote).

## The gap

Offscreen-pre-raster was unset
anywhere in the media source, so nothing
refused a preset offscreen pre-rastering
behaviour the wearer never chose. The
block-network-image pin (step 767) and
the rendering pins did not cover it.
`setOffscreenPreRaster` confirmed
in the android-34 android.jar via javap.

## The fix

`lockDownOffscreenPreRaster` in
`AndroidMediaDecoderSource.kt` pins it
off (the platform default) at creation.
It runs on the standing page (before
JavaScript is enabled, after
`lockDownBlockNetworkImage`) and the
throwaway new-window transport, like
the steps 591-767 lockdowns.

Shell-owned only; no trunk change, so
no SEAM entry is owed.

## Safe, left

- The page's own content: left standing
  deliberately (this pin only refuses a
  preset offscreen pre-rastering
  behaviour for the container; media
  pages keep rendering as before).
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

Harness section 822, 8 checks, 8874
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 821 adjacency moved to the
step-768 call that now follows the
block-network-image pin.
Verify whole `verify.sh` — section
822 PASS (all 8), harness PASS (no
FAIL), Android compile passed, native
127 (NDK gone).
