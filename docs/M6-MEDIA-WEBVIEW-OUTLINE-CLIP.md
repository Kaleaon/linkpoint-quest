# M6 step 628 — media WebViews refuse outline clipping

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `ccc32078d409eac8a9f7e201b8e28fe596ac0b11`
(local `7bfcf18480122a5cb13e8ee64438b86f84948c32`,
tree `e61821aa941300866d181bd01ed5ba680858449f`
verified local = remote).

## The gap

Steps 623/627 cleared the foreground and
background drawables, but outline clipping
is a separate geometry path: a theme or
platform style that enables it would clip
the page to the view outline (rounded
corners and all) inside its prim face,
cutting page pixels the wearer can still
aim at, since the face texture is the
page at 1:1 (step 597).

## The fix

`lockDownOutlineClip` in
`AndroidMediaDecoderSource.kt` refuses it
(`clipToOutline = false`). It runs on the
standing page (before JavaScript is
enabled) and the throwaway new-window
transport, like the steps 591-627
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

Harness section 682, 8 checks, 7754
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 681's adjacency checks moved
to the step-628 call that now follows
the background pin. Whole `verify.sh`
result recorded in the session note.
