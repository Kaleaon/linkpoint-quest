# M6 step 610 — media WebViews refuse fading edges

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `1ed6e31ab01a07ba5edf657dce24a45998912340`
(local `f017e595b1cb4910174ef19bbaed78653bee3c6e`,
tree `a4451dcf2f0becce0d799a5322fc593f576d3962`
verified local = remote).

## The gap

Step 599 pinned the platform
scrollbars and overscroll glow off,
but the fading edges rode their
defaults. The face texture is the page
itself, drawn to a bitmap; a
drag-scroll can paint the platform's
faded vertical/horizontal edge — and
fade the scrollbar thumb — into that
texture: flat chrome with no VR
meaning, obscuring the page the wearer
(and everyone looking at the face)
sees.

## The fix

`lockDownFadingEdges` in
`AndroidMediaDecoderSource.kt` pins
`isVerticalFadingEdgeEnabled`,
`isHorizontalFadingEdgeEnabled` and
`isScrollbarFadingEnabled` off. It
runs on the standing page (before
JavaScript is enabled) and the
throwaway new-window transport, like
the steps 591-609 lockdowns.
Scrolling itself, taps, drag-scroll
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

Harness section 664, 8 checks, 7610
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 663's adjacency checks moved
to the step-610 call that now follows
the debugging pin. Whole `verify.sh`:
harness PASS (section 664 all 8 checks),
Android compile passed,
native 127 (NDK gone).
