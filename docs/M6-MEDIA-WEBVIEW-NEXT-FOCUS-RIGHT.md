# M6 step 655 — media WebViews pin next-focus-right

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `7ecc6a7279ae14a7b7bf314e4298539f06a7a92a`
(local `423d9101b582c95896bc48c5065da0e23b2b5d15`,
tree `13401e1ac15dfb769c2995e56cb5cfeda43c7e9e`
verified local = remote).

## The gap

Next-focus-right was unset anywhere in
the media source, so a theme or platform
style setting `android:nextFocusRight`
could send D-pad-right focus leaving
the media container to an arbitrary view
instead of the platform's own traversal.

## The fix

`lockDownNextFocusRight` in
`AndroidMediaDecoderSource.kt` pins
`nextFocusRightId` to `View.NO_ID`
(the platform default) at creation. It
runs on the standing page (before
JavaScript is enabled) and the throwaway
new-window transport, like the steps
591-654 lockdowns. Focus order stays as
authored.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied
  next-focus-right on the container).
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

Harness section 709, 8 checks, 7970
total; `verify.sh` list updated (the
harness file joins the compile line).
Sections 704-708 adjacency / NO_ID
counts moved to the step-655 call that
now follows the next-focus-left pin.
Whole `verify.sh`: harness PASS
(section 709 all 8) and the Android
compile passed; native 127, NDK gone.
