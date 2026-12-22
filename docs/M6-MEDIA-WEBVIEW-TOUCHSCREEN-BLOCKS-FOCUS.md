# M6 step 636 — media WebViews refuse touchscreen focus blocking

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `a6da91e2cf1dcad6269b2563f45a90743348e946`
(local `b5cb8b8ffed02527282aee4f681d2d92a382efcc`,
tree `4da4b7e9158e5c62e2bfc3f1514fcc00adcc99ce`
verified local = remote).

## The gap

A theme or platform style setting
`touchscreenBlocksFocus` would block
focus for the WebView and its
descendants in touchscreen mode, so a
laser tap on a page field could never
land focus there and the VR keyboard
would type nowhere.

## The fix

`lockDownTouchscreenBlocksFocus` in
`AndroidMediaDecoderSource.kt` refuses
it (`setTouchscreenBlocksFocus(false)`).
It runs on the standing page (before
JavaScript is enabled) and the
throwaway new-window transport, like
the steps 591-635 lockdowns. Taps,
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

Harness section 690, 8 checks, 7818
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 689's adjacency checks moved
to the step-636 call that now follows
the motion-event-splitting pin. Whole
`verify.sh`: harness PASS and the
Android compile passed; native 127,
NDK gone.
