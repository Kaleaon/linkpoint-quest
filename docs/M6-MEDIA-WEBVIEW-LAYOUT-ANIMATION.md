# M6 step 701 — media WebViews pin layout animation

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `00e38f2871a0afd438819a82921cedcea9d5d105`
(local `bc7771cc24e35320080a7cb59ba377862768f213`,
tree `a09690b4ac78c77d37d54f1be83bf429ac8da7ad`
verified local = remote).

## The gap

Layout animation was unset anywhere in
the media source, so a theme or platform
style setting `android:layoutAnimation`
could animate the container's children
in a way the wearer never chose.
The transition group pin (step 700)
did not cover it.

## The fix

`lockDownLayoutAnimation` in
`AndroidMediaDecoderSource.kt` pins it
to null at creation (the platform
default). It runs on the standing page
(before JavaScript is enabled, after
`lockDownTransitionGroup`) and the
throwaway new-window transport, like
the steps 591-700 lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied layout
  animation on the container).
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

Harness section 755, 8 checks, 8338
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 754 adjacency moved to the
step-701 call that now follows the
transition group pin. Whole
`verify.sh`: section 755 all 8 PASS,
no FAIL — harness PASS, Android compile
passed; native 127, NDK gone.
