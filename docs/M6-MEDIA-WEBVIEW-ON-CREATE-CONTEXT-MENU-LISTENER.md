# M6 step 730 — media WebViews pin create context menu listener to null

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `cd6172d0c0c32bcdbe4f430e06c8ced466814df5`
(local `f262e3e0aca281e76a5e17ec3701c09f67f44c95`,
tree `cb12be4e7413ecd6ab28e3fc626466868897bda2`
verified local = remote).

## The gap

Create context menu listener was unset
anywhere in the media source, so nothing
refused a listener that would build a
context menu for the container the wearer
never chose. The focus change listener
pin (step 729) and the long-press /
context click pins did not cover it.

## The fix

`lockDownOnCreateContextMenuListener` in
`AndroidMediaDecoderSource.kt` pins it
to null at creation — the platform
default. It runs on the standing page
(before JavaScript is enabled, after
`lockDownOnFocusChangeListener`)
and the throwaway new-window
transport, like the steps 591-729
lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own content: left
  standing deliberately (this pin only
  refuses a create context menu listener
  for the container).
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

Harness section 784, 8 checks, 8570
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 783 adjacency moved to the
step-730 call that now follows the
focus-change-listener pin.
Verify: first whole `verify.sh` section
784 PASS (all 8), one unrelated timing
failure (kick mid-handshake); rerun whole
— harness PASS (no FAIL), Android compile
passed, native 127 (NDK gone).
