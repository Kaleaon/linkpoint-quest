# M6 step 625 — media WebViews refuse elevation shadow

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `6090e1a6ef4885281233f3ae94ceea75b7ce4902`
(local `08162b61e80e73c847311f0634f0381517eed659`,
tree `4a34d717ec5554db09b57d26766c3f9462f80ff4`
verified local = remote).

## The gap

Step 624 pinned alpha opaque, but
elevation is a separate compositing
path: any elevation or translationZ the
theme or platform style carries would
raise the view in Z and cast a platform
drop shadow around the page inside its
prim face — flat chrome over the pixels
the wearer aims at, since the face
texture is the page at 1:1 (step 597).

## The fix

`lockDownElevation` in
`AndroidMediaDecoderSource.kt` pins
both to zero (`elevation = 0f`,
`translationZ = 0f`). It runs on the
standing page (before JavaScript is
enabled) and the throwaway new-window
transport, like the steps 591-624
lockdowns. The page paints the face
flat; taps, drag-scroll and typing work
as before.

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

Harness section 679, 8 checks, 7730
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 678's adjacency checks moved
to the step-625 call that now follows
the alpha pin. Whole `verify.sh`
result recorded in the session note.
