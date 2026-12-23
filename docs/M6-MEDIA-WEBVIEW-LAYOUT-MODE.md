# M6 step 702 — media WebViews pin layout mode

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `37484bd994f5eb80a20aaad99635d311ae415049`
(local `10c111b3076bb22295f9b6a2e5946049943a82ed`,
tree `768160b5759ff940c248977f734527a5f3a2e6d3`
verified local = remote).

## The gap

Layout mode was unset anywhere in the
media source, so a theme or platform
style setting `android:layoutMode`
could switch the container to
optical-bounds layout in a way the
wearer never chose. The layout
animation pin (step 701) did not
cover it.

## The fix

`lockDownLayoutMode` in
`AndroidMediaDecoderSource.kt` pins it
to clip bounds at creation (the
platform default). It runs on the
standing page (before JavaScript is
enabled, after `lockDownLayoutAnimation`)
and the throwaway new-window
transport, like the steps 591-701
lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied layout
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

Harness section 756, 8 checks, 8346
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 755 adjacency moved to the
step-702 call that now follows the
layout animation pin. Whole
`verify.sh`: section 756 all 8 PASS,
no FAIL — harness PASS, Android compile
passed; native 127, NDK gone.
