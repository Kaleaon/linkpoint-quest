# M6 step 639 — media WebViews pin visibility

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `16dac09594b4babc52e05d6d348cb6afccaf9d7b`
(local `7b3600ee33453b6ab7d9ccb7c61d9f0663d64c93`,
tree `14701a03577b3241550c217a43b8f90fb66b0f45`
verified local = remote).

## The gap

A theme or platform style setting
`visibility=gone` or `invisible` would
leave the prim face blank — the page
loads and answers but never paints,
and nothing later makes it visible.

## The fix

`lockDownVisibility` in
`AndroidMediaDecoderSource.kt` pins
`visibility = View.VISIBLE`. It runs
on the standing page (before
JavaScript is enabled) and the
throwaway new-window transport, like
the steps 591-638 lockdowns. Taps,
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

Harness section 693, 8 checks, 7842
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 692's adjacency checks moved
to the step-639 call that now follows
the enabled-state pin. Whole
`verify.sh`: harness PASS and the
Android compile passed; native 127,
NDK gone.
