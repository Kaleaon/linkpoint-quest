# M6 step 623 — media WebViews refuse foreground

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `a9f796249ed6a900f979a48ed73ecda8c5062a35`
(local `c9e5fbdc00d87f458d6f594d6298a1c3987e10a2`,
tree `9deab37b696f84cea0d2d7b0eb1288fff31ecdb7`
verified local = remote).

## The gap

Step 622 pinned padding to zero, but a
foreground drawable is a separate paint
path: any foreground the theme or
platform style carries (a tint, a
border, a ripple) draws over the page
inside its prim face — flat chrome
obscuring the pixels the wearer aims
at, since the face texture is the page
at 1:1 (step 597).

## The fix

`lockDownForeground` in
`AndroidMediaDecoderSource.kt` clears
the foreground (`foreground = null`).
It runs on the standing page (before
JavaScript is enabled) and the
throwaway new-window transport, like
the steps 591-622 lockdowns. The page
paints the face alone; taps,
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

Harness section 677, 8 checks, 7714
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 676's adjacency checks moved
to the step-623 call that now follows
the padding pin. Whole `verify.sh`
result recorded in the session note.
