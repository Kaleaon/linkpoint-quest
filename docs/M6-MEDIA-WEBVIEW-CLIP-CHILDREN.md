# M6 step 631 — media WebViews refuse unclipped children

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `4992f236170aad212d4a37aa868c2bff397d8287`
(local `e89a446309d610496024dbd106da81d423ac5744`,
tree `9c3aa3868b49d5bf819383c548241b084d74b00b`
verified local = remote).

## The gap

Step 628 refused outline clipping, but
child clipping is a separate geometry
path: WebView is a ViewGroup, and a
theme or platform style that disables
`clipChildren` would let its child
views paint outside the WebView's own
bounds, escaping the prim face the
page is pinned to at 1:1.

## The fix

`lockDownClipChildren` in
`AndroidMediaDecoderSource.kt` pins it
(`clipChildren = true`). It runs on
the standing page (before JavaScript
is enabled) and the throwaway
new-window transport, like the steps
591-630 lockdowns. Taps, drag-scroll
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

Harness section 685, 8 checks, 7778
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 684's adjacency checks moved
to the step-631 call that now follows
the duplicate-parent-state pin. Whole
`verify.sh` result recorded in the
session note.
