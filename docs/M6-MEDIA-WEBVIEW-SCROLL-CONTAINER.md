# M6 step 617 — media WebViews refuse scroll-container window panning

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `3d99d1d6ee25f102c1761442158ef219594fd597`
(local `68f1a2e122efcf93d199c8a3e61b4ec2bef5ed95`,
tree `436d9644c20b940a0544ab227bb24162e08e54d0`
verified local = remote).

## The gap

Steps 599/616 pinned the scrollbars,
overscroll glow and nested scrolling
off, but the view can still be marked
a scroll container, which lets the
flat window manager pan/resize the
window around it (the IME-pan shape)
— flat chrome moving a page that
lives on a prim face, with no flat
keyboard here; the VR keyboard types
synthetically.

## The fix

`lockDownScrollContainer` in
`AndroidMediaDecoderSource.kt` pins
`isScrollContainer = false`. It runs
on the standing page (before
JavaScript is enabled) and the
throwaway new-window transport, like
the steps 591-616 lockdowns.
Drag-scroll inside the page and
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

Harness section 671, 8 checks, 7666
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 670's adjacency checks moved
to the step-617 call that now follows
the nested-scrolling pin. Whole
`verify.sh` result recorded in the
session note.
