# M6 step 632 — media WebViews refuse child drawable state

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `c43f4399519024e4b44c18d27e01ca5c1e142415`
(local `63f5c7955ed5dc759715fc6a462702ffebff863f`,
tree `78486506f45e88a83b0e4c40bd2abbeae38bd34a`
verified local = remote).

## The gap

Step 630 refused the parent view's
state bleeding into the page, but the
inverse path is separate: a theme or
platform style enabling
`addStatesFromChildren` would fold the
WebView's child views' pressed,
focused or selected state into the
WebView's own drawable state, so the
page could paint as interacted-with
from a child the wearer never touched.

## The fix

`lockDownAddStatesFromChildren` in
`AndroidMediaDecoderSource.kt` pins it
(`setAddStatesFromChildren(false)` —
the getter is not `is`-prefixed, so
Kotlin has no synthetic property for
it). It runs on the standing page
(before JavaScript is enabled) and the
throwaway new-window transport, like
the steps 591-631 lockdowns. Taps,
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

Harness section 686, 8 checks, 7786
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 685's adjacency checks moved
to the step-632 call that now follows
the clip-children pin. Whole
`verify.sh`: harness PASS and the
Android compile passed (after two
property-name corrections the compile
leg caught); native 127, NDK gone.
