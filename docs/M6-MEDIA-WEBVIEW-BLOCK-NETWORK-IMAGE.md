# M6 step 767 — media WebViews pin block-network-image off

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `99b61115d667e8bd7d2b2c61803e4d968b690e10`
(local `70d7651c74984812e38554c920f431f29aff41a0`,
tree `ce4790bcbda9eefaa9942f8d4e5ee8d6b8c819b1`
verified local = remote).

## The gap

Block-network-image was unset
anywhere in the media source, so nothing
refused a preset network-image blocking
behaviour the wearer never chose. The
loads-images-automatically pin (step 766)
and the network pins did not cover it.
`setBlockNetworkImage` confirmed
in the android-34 android.jar via javap.

## The fix

`lockDownBlockNetworkImage` in
`AndroidMediaDecoderSource.kt` pins it
off (the platform default) at creation.
It runs on the standing page (before
JavaScript is enabled, after
`lockDownLoadsImagesAutomatically`) and the
throwaway new-window transport, like
the steps 591-766 lockdowns.

Shell-owned only; no trunk change, so
no SEAM entry is owed.

## Safe, left

- The page's own content: left standing
  deliberately (this pin only refuses a
  preset network-image blocking behaviour
  for the container; media pages keep
  loading their images as before).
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

Harness section 821, 8 checks, 8866
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 820 adjacency moved to the
step-767 call that now follows the
loads-images-automatically pin.
Verify whole `verify.sh` — section
821 PASS (all 8), harness PASS (no
FAIL), Android compile passed, native
127 (NDK gone).
