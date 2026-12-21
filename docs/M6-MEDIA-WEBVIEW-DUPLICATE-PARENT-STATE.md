# M6 step 630 — media WebViews refuse duplicate parent state

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `6ee653a2d1743bffd19dfbfeba5152b5f47b5fe4`
(local `4040d8cca02c5b499380953a0264dc9b2275a7cf`,
tree `b0892b31b6adb46fd59ace11e72feb34619b5de3`
verified local = remote).

## The gap

Step 629 refused keep-screen-on, but
duplicate parent state is a separate
state path: a theme or platform style
that enables it would let a parent
view's pressed, focused or selected
state bleed into the page's own
drawable state inside its prim face,
so the page could paint as
interacted-with when the wearer never
touched it.

## The fix

`lockDownDuplicateParentState` in
`AndroidMediaDecoderSource.kt` refuses
it (`isDuplicateParentStateEnabled =
false`). It runs on the standing page
(before JavaScript is enabled) and the
throwaway new-window transport, like
the steps 591-629 lockdowns. Taps,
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

Harness section 684, 8 checks, 7770
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 683's adjacency checks moved
to the step-630 call that now follows
the keep-screen-on pin. Whole
`verify.sh` result recorded in the
session note.
