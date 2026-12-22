# M6 step 656 — media WebViews pin next-focus-up

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `d23fa5202f224e0740da635f8fd6a5c94d97799c`
(local `a09c75ad191cd39895cc1d5b3673b6428abd5184`,
tree `4ce12850287c2bffc8d1c70c2b7bfc2a24f19d98`
verified local = remote).

## The gap

Next-focus-up was unset anywhere in
the media source, so a theme or platform
style setting `android:nextFocusUp`
could send D-pad-up focus leaving
the media container to an arbitrary view
instead of the platform's own traversal.

## The fix

`lockDownNextFocusRight` in
`AndroidMediaDecoderSource.kt` pins
`nextFocusUpId` to `View.NO_ID`
(the platform default) at creation. It
runs on the standing page (before
JavaScript is enabled) and the throwaway
new-window transport, like the steps
591-655 lockdowns. Focus order stays as
authored.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied
  next-focus-up on the container).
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

Harness section 710, 8 checks, 7978
total; `verify.sh` list updated (the
harness file joins the compile line).
Sections 704-709 adjacency / NO_ID
counts moved to the step-656 call that
now follows the next-focus-right pin.
Whole `verify.sh`: harness PASS
(section 710 all 8) and the Android
compile passed; native 127, NDK gone.
