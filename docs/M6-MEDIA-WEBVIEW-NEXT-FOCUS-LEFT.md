# M6 step 654 — media WebViews pin next-focus-left

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `5d83fab36c080c9efdbe3b7f41c7f596c1a18f56`
(local `7880881f0db99d554670cc6520503cffed198707`,
tree `8f62a301f18a9737d210cbcdbb053f9c38db8e51`
verified local = remote).

## The gap

Next-focus-left was unset anywhere in
the media source, so a theme or platform
style setting `android:nextFocusLeft`
could send D-pad-left focus leaving
the media container to an arbitrary view
instead of the platform's own traversal.

## The fix

`lockDownNextFocusLeft` in
`AndroidMediaDecoderSource.kt` pins
`nextFocusLeftId` to `View.NO_ID`
(the platform default) at creation. It
runs on the standing page (before
JavaScript is enabled) and the throwaway
new-window transport, like the steps
591-653 lockdowns. Focus order stays as
authored.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied
  next-focus-left on the container).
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

Harness section 708, 8 checks, 7962
total; `verify.sh` list updated (the
harness file joins the compile line).
Sections 704-707 adjacency / NO_ID
counts moved to the step-654 call that
now follows the next-focus-forward pin.
Whole `verify.sh`: harness PASS
(section 708 all 8) and the Android
compile passed; native 127, NDK gone.
