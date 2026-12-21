# M6 step 616 — media WebViews refuse nested scrolling

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `98ca76388600a2fb20369dbaf3aaa139ccd43288`
(local `607c35c997220c0d6b5beaa550bffe0d81ce2df1`,
tree `75772aba18d762cb84e1dcba4c5ac46144964fe8`
verified local = remote).

## The gap

Step 599 pinned the scrollbars and
overscroll glow off, but nested
scrolling rode its default: a
drag-scroll that reaches the page's
edge can hand its remaining motion to
a flat parent view through the nested
scrolling protocol — motion the
wearer aimed at the page moving
chrome outside VR instead. There is
no scrolling parent here; the page is
the whole surface.

## The fix

`lockDownNestedScrolling` in
`AndroidMediaDecoderSource.kt` pins
`isNestedScrollingEnabled = false`.
It runs on the standing page (before
JavaScript is enabled) and the
throwaway new-window transport, like
the steps 591-615 lockdowns.
Drag-scroll inside the page works as
before.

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

Harness section 670, 8 checks, 7658
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 669's adjacency checks moved
to the step-616 call that now follows
the handwriting pin. Whole
`verify.sh` result recorded in the
session note.
