# M6 step 624 — media WebViews refuse alpha fade

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `22f323d7aff366aaae1c240c1545a365b719c17d`
(local `8ca054316d2661a308bbe678989544acac84821e`,
tree `b3bd6491f7d1872c562856d64a31f703b1dcb5a9`
verified local = remote).

## The gap

Step 623 cleared the foreground, but
view alpha is a separate compositing
path: any alpha below 1 the theme or
platform style carries would fade the
whole page inside its prim face —
washing out the pixels the wearer aims
at, since the face texture is the page
at 1:1 (step 597).

## The fix

`lockDownAlpha` in
`AndroidMediaDecoderSource.kt` pins
alpha to fully opaque (`alpha = 1f`).
It runs on the standing page (before
JavaScript is enabled) and the
throwaway new-window transport, like
the steps 591-623 lockdowns. The page
paints the face at full strength; taps,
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

Harness section 678, 8 checks, 7722
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 677's adjacency checks moved
to the step-624 call that now follows
the foreground pin. Whole `verify.sh`
result recorded in the session note.
