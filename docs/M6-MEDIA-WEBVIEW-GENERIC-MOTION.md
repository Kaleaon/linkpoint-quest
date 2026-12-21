# M6 step 619 — media WebViews refuse generic motion

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `f78f33bb7c3e85194e47019b465692a5fbb3df6b`
(local `6008b723e5dc41b3b79d9fc0fff26dabe8a286f6`,
tree `3eace041e513674673c7204841ff49899a06d248`
verified local = remote).

## The gap

Step 618 refused hover, but generic
motion is a separate platform path: a
flat mouse wheel or stylus motion over
the view scrolls the page and raises
wheel events — motion the wearer never
made, since the laser arrives as
synthetic touch and drag-scroll is
touch.

## The fix

`lockDownGenericMotion` in
`AndroidMediaDecoderSource.kt`
consumes every generic motion event
(`setOnGenericMotionListener { _, _ -> true }`).
It runs on the standing page (before
JavaScript is enabled) and the
throwaway new-window transport, like
the steps 591-618 lockdowns. Taps,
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

Harness section 673, 8 checks, 7682
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 672's adjacency checks moved
to the step-619 call that now follows
the hover pin. Whole `verify.sh`
result recorded in the session note.
