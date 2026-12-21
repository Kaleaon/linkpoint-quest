# M6 step 627 — media WebViews refuse background drawable

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `00229d711fdb3da241f70d8f9a8ccc1d5fc4af9d`
(local `01ebcbf79538ae4dedfc54d7af3e7107e3488c8e`,
tree `ee43cbdae4004a83d98c7fb289a4971f1b532af9`
verified local = remote).

## The gap

Step 623 cleared the foreground, but the
background is a separate paint path: any
background drawable the theme or platform
style carries would paint behind the page
inside its prim face, showing through
wherever the page is transparent and
tinting the pixels the wearer aims at,
since the face texture is the page at 1:1
(step 597).

## The fix

`lockDownBackground` in
`AndroidMediaDecoderSource.kt` clears the
background (`background = null`). It runs
on the standing page (before JavaScript is
enabled) and the throwaway new-window
transport, like the steps 591-626
lockdowns. Taps, drag-scroll and typing
work as before.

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

Harness section 681, 8 checks, 7746
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 680's adjacency checks moved
to the step-627 call that now follows
the transform pin. Whole `verify.sh`
result recorded in the session note.
