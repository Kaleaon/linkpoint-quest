# M6 step 683 — media WebViews pin background tint mode

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `4faada78d665b3d6a4c5ebf422dcaadba8b4e668`
(local `c91ca8ecbe94f11b7cc865b92772a00bdc0c398e`,
tree `ae857d06540461e178073e295cfaa1e6ffd7df45`
verified local = remote).

## The gap

Background tint mode was unset anywhere
in the media source, so a theme or
platform style setting
`android:backgroundTintMode` could
choose how a tint blends over the
media container the wearer never chose,
even though the background and its
tint list are pinned to null. The
tint list pins (steps 681-682) did not
cover the blend mode.

## The fix

`lockDownBackgroundTintMode` in
`AndroidMediaDecoderSource.kt` pins
`backgroundTintMode = null` at creation.
It runs on the standing page (before
JavaScript is enabled, after
`lockDownForegroundTintList`)
and the throwaway new-window transport,
like the steps 591-682 lockdowns. The
page's own rendering is untouched.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied tint
  mode on the container).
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
- Text autosizing / layout algorithm:
  could change how authored pages lay
  out; a later survey's / Joe's call,
  not a chrome pin.

## Verification

Harness section 737, 8 checks, 8194
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 736 adjacency moved to the
step-683 call that now follows the
foreground tint pin. Whole
`verify.sh`: section 737 all 8 PASS,
harness PASS, Android compile passed;
native 127, NDK gone.
