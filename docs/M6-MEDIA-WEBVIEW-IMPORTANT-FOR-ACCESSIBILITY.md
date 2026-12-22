# M6 step 645 — media WebViews pin accessibility importance

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `47b4ecfe1079b502001d2f3e4bb48dba20e51bf6`
(local `c474661119369670b564bb0f1100ab071ec4053a`,
tree `acb5b6910e1a58669d185a95e543dac96fc0ac4b`
verified local = remote).

## The gap

Accessibility importance was unset
anywhere in the media source, so a
theme or platform style setting
`android:importantForAccessibility`
to `noHideDescendants` could hide the
whole page from accessibility
services, or `yes` could force the
container itself into the tree.

## The fix

`lockDownImportantForAccessibility` in
`AndroidMediaDecoderSource.kt` pins
`importantForAccessibility` to
`View.IMPORTANT_FOR_ACCESSIBILITY_AUTO`
(the platform default) at creation.
It runs on the standing page (before
JavaScript is enabled) and the
throwaway new-window transport, like
the steps 591-644 lockdowns. The
page's descendants stay readable by
accessibility services as before.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied
  importance override).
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

Harness section 699, 8 checks, 7890
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 698's adjacency checks moved
to the step-645 call that now follows
the content-description pin. Whole
`verify.sh`: harness PASS (section
699 all 8) and the Android compile
passed; native 127, NDK gone.
