# M6 step 769 — media WebViews pin allow-universal-access-from-file-URLs off

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## The gap

Allow-universal-access-from-file-URLs
was unset anywhere in the media source,
so nothing refused a preset universal
file-URL access behaviour the wearer
never chose. The offscreen-pre-raster
pin (step 768) and the file-access pins
did not cover it.
`setAllowUniversalAccessFromFileURLs`
confirmed in the android-34 android.jar
via javap.

## The fix

`lockDownAllowUniversalAccessFromFileURLs`
in `AndroidMediaDecoderSource.kt` pins
it off (the platform default) at
creation. It runs on the standing page
(before JavaScript is enabled, after
`lockDownOffscreenPreRaster`) and the
throwaway new-window transport, like
the steps 591-768 lockdowns.

Shell-owned only; no trunk change, so
no SEAM entry is owed.

## Safe, left

- The page's own content: left standing
  deliberately (this pin only refuses a
  preset universal file-URL access
  behaviour for the container; media
  pages keep loading as before).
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

Harness section 823, 8 checks, 8882
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 822 adjacency moved to the
step-769 call that now follows the
offscreen-pre-raster pin.
