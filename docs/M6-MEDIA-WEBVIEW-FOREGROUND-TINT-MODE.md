# M6 step 684 — media WebViews pin foreground tint mode

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `85df23365b6e686469cf78093007c18f05911ed5`
(local `3da0c83faa07233fb8fc5cc0c081705619d560db`,
tree `30c919ebc01090f6ceff980a33acdef35ac96ce6`
verified local = remote).

## The gap

Foreground tint mode was unset anywhere
in the media source, so a theme or
platform style setting
`android:foregroundTintMode` could
choose how a tint blends over the
media container the wearer never chose,
even though the foreground and its
tint list are pinned to null. The
tint mode pin (step 683) covered only
the background blend mode.

## The fix

`lockDownForegroundTintMode` in
`AndroidMediaDecoderSource.kt` pins
`foregroundTintMode = null` at creation.
It runs on the standing page (before
JavaScript is enabled, after
`lockDownBackgroundTintMode`)
and the throwaway new-window transport,
like the steps 591-683 lockdowns. The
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

Harness section 738, 8 checks, 8202
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 737 adjacency moved to the
step-684 call that now follows the
background tint mode pin. Whole
`verify.sh`: section 738 all 8 PASS,
harness PASS, Android compile passed;
native 127, NDK gone.
