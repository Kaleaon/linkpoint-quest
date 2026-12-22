# M6 step 657 — media WebViews pin next-focus-down

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `bc669684bdcbd043ca92790b4bda34242d11552c`
(local `58ad0788aef28c9cbcd1c9cf8d540f6c20f27286`,
tree `271e90b2b92b41fdcd97b0035cff59c318de01ee`
verified local = remote).

## The gap

Next-focus-down was unset anywhere in
the media source, so a theme or platform
style setting `android:nextFocusDown`
could send D-pad-down focus leaving
the media container to an arbitrary view
instead of the platform's own traversal.

## The fix

`lockDownNextFocusDown` in
`AndroidMediaDecoderSource.kt` pins
`nextFocusDownId` to `View.NO_ID`
(the platform default) at creation. It
runs on the standing page (before
JavaScript is enabled) and the throwaway
new-window transport, like the steps
591-656 lockdowns. Focus order stays as
authored.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied
  next-focus-down on the container).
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

Harness section 711, 8 checks, 7986
total; `verify.sh` list updated (the
harness file joins the compile line).
Sections 704-710 adjacency / NO_ID
counts moved to the step-657 call that
now follows the next-focus-up pin.
Whole `verify.sh`: harness PASS
(section 711 all 8; first
run SIGTERM mid-compile, rerun whole) and the Android
compile passed; native 127, NDK gone.
