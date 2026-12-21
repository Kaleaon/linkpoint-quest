# M6 step 634 — media WebViews refuse layout-transition animation

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `e58302cf1bb8c77ba559d440d01b2dad963f09d3`
(local `ee8636f13ae04ab355b1888805d18f3f4faeafd1`,
tree `6d4d7273e04d8336e9e08811d9aa3a1b44851ec9`
verified local = remote).

## The gap

A theme or platform style enabling
`animateLayoutChanges` would install a
`LayoutTransition` animating the
WebView's child views as they are added
or removed, moving or fading page
children inside the prim face away from
the 1:1 laser aim.

## The fix

`lockDownLayoutTransition` in
`AndroidMediaDecoderSource.kt` refuses
it (`layoutTransition = null`). It runs
on the standing page (before JavaScript
is enabled) and the throwaway
new-window transport, like the steps
591-633 lockdowns. Taps, drag-scroll
and typing work as before.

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

Harness section 688, 8 checks, 7802
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 687's adjacency checks moved
to the step-634 call that now follows
the clip-to-padding pin. Whole
`verify.sh`: harness PASS and the
Android compile passed; native 127,
NDK gone.
