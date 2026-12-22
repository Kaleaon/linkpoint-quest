# M6 step 648 — media WebViews pin accessibility pane title

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `ef59d1a6f2041981f89b3d84a12223a468ec927d`
(local `98f8f46c938bc9584fb15085ca6b7343b59cacc1`,
tree `7831caedee81016254c01320daca7a97e338d6b2`
verified local = remote).

## The gap

Accessibility pane title was unset
anywhere in the media source, so a
theme or platform style setting
`android:accessibilityPaneTitle` could
make an accessibility service announce
a stock pane title for the container
itself ahead of the page's own title.

## The fix

`lockDownAccessibilityPaneTitle` in
`AndroidMediaDecoderSource.kt` pins
`accessibilityPaneTitle` to `null`
(the platform default) at creation.
It runs on the standing page (before
JavaScript is enabled) and the
throwaway new-window transport, like
the steps 591-647 lockdowns. The
page's own title stays readable by
accessibility services as before.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied pane
  title on the container).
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

Harness section 702, 8 checks, 7914
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 701's adjacency checks moved
to the step-648 call that now follows
the accessibility-heading pin.
Whole `verify.sh`: harness PASS
(section 702 all 8) and the Android
compile passed; native 127, NDK gone.
