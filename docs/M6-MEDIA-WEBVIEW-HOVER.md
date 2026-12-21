# M6 step 618 — media WebViews refuse hover

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `b8952dafbc9b7f165f0d1dd2b54e1fd8f075e2a0`
(local `8c1781f49431f5f690386044f91d7d4b5a09fe43`,
tree `cab107bd66539bbfa60bfabd1eb912e03354e95c`
verified local = remote).

## The gap

Steps 598/605 refused long-press and
context click, but hover is a separate
platform path: a flat mouse or stylus
hovering the view raises the page's
`:hover` state and its title tooltip
— flat chrome over a prim face, and a
hover the wearer never made, since the
laser arrives as synthetic touch,
never hover.

## The fix

`lockDownHover` in
`AndroidMediaDecoderSource.kt`
consumes every hover event
(`setOnHoverListener { _, _ -> true }`).
It runs on the standing page (before
JavaScript is enabled) and the
throwaway new-window transport, like
the steps 591-617 lockdowns. Taps,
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

Harness section 672, 8 checks, 7674
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 671's adjacency checks moved
to the step-618 call that now follows
the scroll-container pin. Whole
`verify.sh` result recorded in the
session note.
