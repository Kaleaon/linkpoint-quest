# M6 step 757 — media WebViews pin network availability to available

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `5ff4626aa707a0d94a6bb9abf72fcabf6fe06e23`
(local `d24705c35aa8e31a8927b83dff164f48c5f7ffe3`,
tree `97208b94ca3ac3f7f194dea17b8a63e0132cee90`
verified local = remote).

## The gap

Network availability was unset anywhere
in the media source, so nothing
refused a preset offline hint
wearer never chose. The layer paint
pin (step 756) did not cover it.
`setNetworkAvailable` confirmed in the
android-34 android.jar via javap.

## The fix

`lockDownNetworkAvailable` in
`AndroidMediaDecoderSource.kt` pins
it to available (the platform default)
at creation. It runs on the standing
page (before JavaScript is enabled,
after `lockDownLayerPaint`) and
the throwaway new-window transport,
like the steps 591-756 lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own content: left
  standing deliberately (this pin only
  refuses a preset offline hint for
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

Harness section 811, 8 checks, 8786
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 810 adjacency moved to the
step-757 call that now follows the
layer paint pin.
Verify whole `verify.sh` — section
811 PASS (all 8) on every run; first
two runs each had one unrelated timing
failure (kick mid-handshake; texture
fetcher connect), third run harness
PASS (8786, no FAIL), Android compile
passed, native 127 (NDK gone).
