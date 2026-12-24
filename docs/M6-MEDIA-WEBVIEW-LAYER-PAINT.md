# M6 step 756 — media WebViews pin layer paint to none

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `8bd5c6b6daadf308effca1fb813a6725d26bc2b5`
(local `3e25f595b078afa92b3cbcb29712ef02fba89938`,
tree `65b9a181132c3056f80fa0b2489f8011829a1d12`
verified local = remote).

## The gap

The layer paint was unset anywhere
in the media source, so nothing
refused a preset layer paint
wearer never chose. The animation
pin (step 755) and the layer-type
pin did not cover it. `setLayerPaint`
confirmed in the android-34
android.jar via javap.

## The fix

`lockDownLayerPaint` in
`AndroidMediaDecoderSource.kt` pins
it to none (the platform default)
at creation. It runs on the standing
page (before JavaScript is enabled,
after `lockDownAnimation`) and
the throwaway new-window transport,
like the steps 591-755 lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own content: left
  standing deliberately (this pin only
  refuses a preset layer paint for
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

Harness section 810, 8 checks, 8778
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 809 adjacency moved to the
step-756 call that now follows the
animation pin.
Verify whole `verify.sh` — section
810 PASS (all 8); first run had one
unrelated timing failure (region
crossing re-enter), rerun harness
PASS (no FAIL), Android compile
passed, native 127 (NDK gone).
