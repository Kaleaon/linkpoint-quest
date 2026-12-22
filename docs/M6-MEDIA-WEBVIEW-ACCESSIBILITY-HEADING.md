# M6 step 647 — media WebViews pin accessibility heading

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `8a8f10a07637c4fdfbfa5a82ec81c0e49d855ae6`
(local `f5c2a2372c84b4d8c94fdbba5e95f0cada3b7ef9`,
tree `b330bffd61a190271fae16e1fe49dea7fa147a41`
verified local = remote).

## The gap

Accessibility heading was unset
anywhere in the media source, so a
theme or platform style setting
`android:accessibilityHeading` could
make the container itself a heading
in accessibility navigation ahead of
the page's own headings.

## The fix

`lockDownAccessibilityHeading` in
`AndroidMediaDecoderSource.kt` pins
`isAccessibilityHeading` to `false`
(the platform default) at creation.
It runs on the standing page (before
JavaScript is enabled) and the
throwaway new-window transport, like
the steps 591-646 lockdowns. The
page's own headings stay navigable
by accessibility services as before.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied
  heading role on the container).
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

Harness section 701, 8 checks, 7906
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 700's adjacency checks moved
to the step-647 call that now follows
the screen-reader-focusability pin.
Whole `verify.sh`: first run
SIGTERM-killed mid-harness with no
failures shown; rerun harness PASS
(section 701 all 8) and the Android
compile passed; native 127, NDK gone.
