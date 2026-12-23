# M6 step 704 — media WebViews pin animation cache

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `971d65a8a978bea04916f3fee7c2bd87e148785c`
(local `a5f8a95efa50f92a05c752c0401aa6ac722ad696`,
tree `44fd019cedda682ed91d336e60f7dce966a06360`
verified local = remote).

## The gap

Animation cache was unset anywhere
in the media source, so a theme or
platform style setting
`android:animationCache` could change
container child animation caching in
a way the wearer never chose. The
persistent drawing cache pin (step
703) did not cover it.

## The fix

`lockDownAnimationCache` in
`AndroidMediaDecoderSource.kt` pins it
on at creation (the platform
default). It runs on the standing
page (before JavaScript is enabled,
after `lockDownPersistentDrawingCache`)
and the throwaway new-window
transport, like the steps 591-703
lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied
  animation cache on the container).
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

Harness section 758, 8 checks, 8362
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 757 adjacency moved to the
step-704 call that now follows the
persistent drawing cache pin. Whole
`verify.sh` — section 758 all 8 PASS,
no FAIL, harness PASS, Android
compile passed; native 127, NDK gone.
