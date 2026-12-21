# M6 step 615 — media WebViews refuse stylus handwriting

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `c240ac6087f1a4948407ac39b97f72bb63eb1014`
(local `48ea10a72ceb053e3744aeec6ffa019ce2651d6d`,
tree `d4505c397b9cf5f0e94c6bd82655f82c32ba0a47`
verified local = remote).

## The gap

Steps 600 and 603 kept the platform
Autofill framework and text classifier
out of what the wearer types into an
object-owner page's fields. Automatic
stylus handwriting is a separate input
reader, and it rode its default: on
API 34+ a WebView text field supports
stylus handwriting by default, so
stylus motion in a field can start the
platform IME's handwriting mode —
strokes read by a recogniser outside
the page and outside VR, in a flat
mode the wearer in VR cannot see or
dismiss. The VR keyboard is the typing
path here; no stylus surface exists.

## The fix

`lockDownHandwriting` in
`AndroidMediaDecoderSource.kt` pins
`setAutoHandwritingEnabled(false)`
(API 33+; older runtimes have no such
switch). It runs on the standing page
(before JavaScript is enabled) and the
throwaway new-window transport, like
the steps 591-614 lockdowns. Taps,
drag-scroll and typing work as before.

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

Harness section 669, 8 checks, 7650
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 668's adjacency checks moved
to the step-615 call that now follows
the force-dark pin, and section 607's
TIRAMISU count moved to two (the
darkening and handwriting guards). Whole
`verify.sh` result recorded in the
session note.
