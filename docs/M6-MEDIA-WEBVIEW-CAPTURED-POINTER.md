# M6 step 620 — media WebViews refuse captured pointer

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `77a2d1aeaf236c91773751f9a6b1c2a57803c037`
(local `5df62ffabad2ca884193e71abda7adc030377fae`,
tree `7359036be49943747460ab34b5ba3480e12e9340`
verified local = remote).

## The gap

Steps 618/619 refused hover and generic
motion, but captured pointer is a
separate platform path: a flat mouse
whose pointer the window captured feeds
raw motion to the view — motion the
wearer never made, since the laser
arrives as synthetic touch.

## The fix

`lockDownCapturedPointer` in
`AndroidMediaDecoderSource.kt`
consumes every captured-pointer event
(`setOnCapturedPointerListener { _, _ -> true }`).
It runs on the standing page (before
JavaScript is enabled) and the
throwaway new-window transport, like
the steps 591-619 lockdowns. Taps,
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

Harness section 674, 8 checks, 7690
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 673's adjacency checks moved
to the step-620 call that now follows
the generic-motion pin. Whole
`verify.sh` result recorded in the
session note.
