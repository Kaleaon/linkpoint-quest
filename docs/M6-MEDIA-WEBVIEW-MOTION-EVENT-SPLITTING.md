# M6 step 635 — media WebViews refuse motion-event splitting

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `d4f19ca62e175de2e9c7f667fd058692c31594fe`
(local `9cca5be5e01399b819b08dca1852f8a2863056e7`,
tree `2b764293e031ed8d1f988e5ebf3f1029ac92fe84`
verified local = remote).

## The gap

Motion-event splitting is on by
default, so a second pointer could be
dispatched to a different child view
than the one the laser press landed on,
splitting one gesture across page
children instead of the single-pointer
drag the face models.

## The fix

`lockDownMotionEventSplitting` in
`AndroidMediaDecoderSource.kt` refuses
it (`setMotionEventSplittingEnabled(false)`).
It runs on the standing page (before
JavaScript is enabled) and the
throwaway new-window transport, like
the steps 591-634 lockdowns. Taps,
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

Harness section 689, 8 checks, 7810
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 688's adjacency checks moved
to the step-635 call that now follows
the layout-transition pin. Whole
`verify.sh`: harness PASS and the
Android compile passed; native 127,
NDK gone.
