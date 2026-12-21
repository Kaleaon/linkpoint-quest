# M6 step 613 — media WebViews filter obscured touches

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `fcd0c22610f5697fd5d4246f80f44415ff6ca722`
(local `9601494a33ea88a7193df5c53492fb503cc48129`,
tree `8dc98871cefbaf91b589736472a6f796cf1e4b94`
verified local = remote).

## The gap

Steps 591-612 pinned the media page's
storage, chrome and debugging surfaces,
but touch filtering when obscured rode
its default (`filterTouchesWhenObscured`,
false). A touch the platform flagged as
arriving while the window was obscured
by another window — the tapjacking
shape, where what the wearer sees is
not what receives the tap — would still
reach the object owner's page. The
wearer's own taps arrive as synthetic
events this source dispatches
(`dispatchTouchEvent`), carrying no
obscured flag, so they are not the kind
filtering refuses.

## The fix

`lockDownObscuredTouches` in
`AndroidMediaDecoderSource.kt` pins
`filterTouchesWhenObscured = true`. It
runs on the standing page (before
JavaScript is enabled) and the throwaway
new-window transport, like the steps
591-612 lockdowns. Taps, drag-scroll and
typing work as before; only touches the
platform marks obscured are refused.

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

Harness section 667, 8 checks, 7634
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 666's adjacency checks moved
to the step-613 call that now follows
the state-saving pin. Whole
`verify.sh` result recorded in the
session note.
