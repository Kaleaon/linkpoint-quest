# M6 step 768 — media WebViews pin offscreen-pre-raster off

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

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
