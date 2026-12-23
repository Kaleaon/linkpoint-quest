# M6 step 700 — media WebViews pin transition group

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `84ca0e060d84d2d69fda04bbafbff99c9018acf1`
(local `d6ae78d63e95065622ca1f27ff2c337cfa5ef652`,
tree `afe7bb0edfc624d2a946c48fb6bc2066d9ef2245`
verified local = remote).

## The gap

Transition group was unset anywhere in
the media source, so a theme or platform
style setting `android:transitionGroup`
could make the container a transition
group in a way the wearer never chose.
The reveal-on-focus hint pin (step 699)
did not cover it.

## The fix

`lockDownTransitionGroup` in
`AndroidMediaDecoderSource.kt` pins it
to false at creation (the platform
default). It runs on the standing page
(before JavaScript is enabled, after
`lockDownRevealOnFocusHint`) and the
throwaway new-window transport, like
the steps 591-699 lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied group
  flag on the container).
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

Harness section 754, 8 checks, 8330
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 753 adjacency moved to the
step-700 call that now follows the
reveal-on-focus hint pin. Whole
`verify.sh`: section 754 all 8 PASS,
no FAIL — harness PASS, Android compile
passed; native 127, NDK gone.
