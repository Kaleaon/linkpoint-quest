# M6 step 622 — media WebViews refuse padding

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `9b6060ec0f9bace5f742dfb621ad0b599069dc5e`
(local `581c0d35f0fae5dba8a54efb2bb1462755e29bd0`,
tree `37c83d0c8cb13fec7d5ce689a18f467960a0e503`
verified local = remote).

## The gap

Step 621 refused window insets, but
view padding is a separate geometry
path: any padding the theme or
platform style carries would inset the
page inside its prim face and shift
laser clicks off the pixels they aim
at, since the face texture is the page
at 1:1 (step 597).

## The fix

`lockDownPadding` in
`AndroidMediaDecoderSource.kt` pins
padding to zero on every side
(`setPadding(0, 0, 0, 0)`). It runs on
the standing page (before JavaScript
is enabled) and the throwaway
new-window transport, like the steps
591-621 lockdowns. The page fills the
face exactly; taps, drag-scroll and
typing work as before.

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

Harness section 676, 8 checks, 7706
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 675's adjacency checks moved
to the step-622 call that now follows
the window-insets pin. Whole
`verify.sh` result recorded in the
session note.
