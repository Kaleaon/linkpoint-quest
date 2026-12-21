# M6 step 626 — media WebViews refuse view transform

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `343ce8106b91090ae36540568a5d1d9718485875`
(local `e1636cff819f81d324a11b5481c36539edf68bd3`,
tree `4d059e8d914206397fd471dc5ac23a7af37ae6de`
verified local = remote).

## The gap

Step 625 pinned elevation flat, but the
view transform is a separate geometry
path: any rotation, scale or translation
the theme or platform style carries would
tilt, resize or offset the page inside
its prim face — shifting every pixel away
from where the laser aims, since the face
texture is the page at 1:1 (step 597).

## The fix

`lockDownTransform` in
`AndroidMediaDecoderSource.kt` pins the
identity transform (`rotation`,
`rotationX`, `rotationY` = 0f; `scaleX`,
`scaleY` = 1f; `translationX`,
`translationY` = 0f). It runs on the
standing page (before JavaScript is
enabled) and the throwaway new-window
transport, like the steps 591-625
lockdowns. Taps, drag-scroll and typing
work as before.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Trunk `Caps.fetch` reply parse:
  vendored, a SEAM divergence if taken;
  the step-588 shell filter is the check.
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
- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately.
- Text autosizing / layout algorithm
  and initial-focus semantics: both
  could change how authored pages lay
  out or how the VR keyboard's
  `requestFocus` lands in a field;
  a later survey's / Joe's call, not
  a chrome pin.

## Verification

Harness section 680, 8 checks, 7738
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 679's adjacency checks moved
to the step-626 call that now follows
the elevation pin. Whole `verify.sh`
result recorded in the session note.
