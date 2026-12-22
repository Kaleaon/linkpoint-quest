# M6 step 659 — media WebViews pin focused-by-default

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `df9edcdf0750338a5313a7d1c2c1ea9d7d4e1cc8`
(local `f3e497210a48755e2441b3f981776ed0e143d8c0`,
tree `642f1d8487e5c8e1893eb2d489a2c30cde81c9cf`
verified local = remote).

## The gap

Focused-by-default was unset anywhere
in the media source, so a theme or
platform style setting
`android:focusedByDefault` could make
the media container the default focus
target and steal initial focus from
the page / viewer.

## The fix

`lockDownFocusedByDefault` in
`AndroidMediaDecoderSource.kt` pins
`isFocusedByDefault` to false (the
platform default) at creation. It runs
on the standing page (before JavaScript
is enabled) and the throwaway
new-window transport, like the steps
591-658 lockdowns. Focus stays as
authored / requested; an explicit
`requestFocus` still works.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied
  default-focus claim on the
  container).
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

Harness section 713, 8 checks, 8002
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 712 adjacency moved to the
step-659 call that now follows the
keyboard-navigation-cluster pin. Whole
`verify.sh`: harness PASS (section 713
all 8) and the Android compile passed;
native 127, NDK gone.
