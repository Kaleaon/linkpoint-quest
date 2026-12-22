# M6 step 640 — media WebViews pin state-list animator

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `74427535686bef43e6922c363859ca9d9939ab9e`
(local `9bc51fedc57004a7eb2da396fae72878adcd892a`,
tree `c6574545d3af429314e83e969bb313d1a7c1549b`
verified local = remote).

## The gap

A theme or platform style setting a
state-list animator would animate the
view on pressed/focused state — the
usual animator raises elevation and
translation, so a laser tap would
shift and shadow the prim face in its
captured texture.

## The fix

`lockDownStateListAnimator` in
`AndroidMediaDecoderSource.kt` pins
`stateListAnimator = null`. It runs
on the standing page (before
JavaScript is enabled) and the
throwaway new-window transport, like
the steps 591-639 lockdowns. Taps,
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

Harness section 694, 8 checks, 7850
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 693's adjacency checks moved
to the step-640 call that now follows
the visibility pin. Whole
`verify.sh`: harness PASS and the
Android compile passed; native 127,
NDK gone.
