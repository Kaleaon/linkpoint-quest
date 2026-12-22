# M6 step 653 — media WebViews pin next-focus-forward

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `75a90a916e73bc64f1d1b83dcf99b27a715f34cc`
(local `3967709b90307b6d0f486fdfef16bf3594f39b2c`,
tree `4c965762874fcc0533a270e72b88e0144320a79e`
verified local = remote).

## The gap

Next-focus-forward was unset anywhere in
the media source, so a theme or platform
style setting `android:nextFocusForward`
could send keyboard/D-pad focus leaving
the media container to an arbitrary view
instead of the platform's own traversal.

## The fix

`lockDownNextFocusForward` in
`AndroidMediaDecoderSource.kt` pins
`nextFocusForwardId` to `View.NO_ID`
(the platform default) at creation. It
runs on the standing page (before
JavaScript is enabled) and the throwaway
new-window transport, like the steps
591-652 lockdowns. Focus order stays as
authored.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied
  next-focus-forward on the container).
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
- Text autosizing / layout algorithm
  and initial-focus semantics: both
  could change how authored pages lay
  out or how the VR keyboard's
  `requestFocus` lands in a field;
  a later survey's / Joe's call, not
  a chrome pin.

## Verification

Harness section 707, 8 checks, 7954
total; `verify.sh` list updated (the
harness file joins the compile line).
Sections 704-706 adjacency / NO_ID
counts moved to the step-653 call that
now follows the label-for pin.
Whole `verify.sh`: harness PASS
(section 707 all 8) and the Android
compile passed; native 127, NDK gone.
