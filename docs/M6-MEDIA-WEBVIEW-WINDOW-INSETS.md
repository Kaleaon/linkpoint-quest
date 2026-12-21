# M6 step 621 — media WebViews refuse window insets

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `f5688131c3a7e12ca953b2f0b77a70a64e85a347`
(local `ea7f0a22c3dae61d3f41d8a8e121de55bb994783`,
tree `d46beb7e27fbb680b2e0e1d4d5004848e82b61b6`
verified local = remote).

## The gap

Steps 617-620 refused flat
scroll-container panning and flat
pointer motion, but window insets are
a separate platform path: a flat
window's status-bar or IME insets
could pad the page inside its prim
face — chrome geometry the wearer
never asked for, since no flat window
frames this view.

## The fix

`lockDownWindowInsets` in
`AndroidMediaDecoderSource.kt` refuses
system-window fitting
(`fitsSystemWindows = false`) and
passes insets through unapplied
(`setOnApplyWindowInsetsListener { _, insets -> insets }`).
It runs on the standing page (before
JavaScript is enabled) and the
throwaway new-window transport, like
the steps 591-620 lockdowns. Taps,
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

Harness section 675, 8 checks, 7698
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 674's adjacency checks moved
to the step-621 call that now follows
the captured-pointer pin. Whole
`verify.sh` result recorded in the
session note.
