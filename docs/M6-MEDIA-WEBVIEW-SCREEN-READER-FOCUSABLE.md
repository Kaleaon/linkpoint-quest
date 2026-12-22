# M6 step 646 — media WebViews pin screen-reader focusability

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `29db7c9fdb55f5b3082df46038f01a91d2bcad69`
(local `b17a8f6b85ad193d65d867237bb33544be9e8c2e`,
tree `26466ef6ed92b57d476f6051efe8f1b4c4032bd2`
verified local = remote).

## The gap

Screen-reader focusability was unset
anywhere in the media source, so a
theme or platform style setting
`android:screenReaderFocusable` could
make the container itself a
screen-reader focus stop ahead of the
page's own content.

## The fix

`lockDownScreenReaderFocusable` in
`AndroidMediaDecoderSource.kt` pins
`isScreenReaderFocusable` to `false`
(the platform default) at creation.
It runs on the standing page (before
JavaScript is enabled) and the
throwaway new-window transport, like
the steps 591-645 lockdowns. The
page's descendants stay readable and
focusable by accessibility services
as before.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied
  screen-reader focus stop on the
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
- Text autosizing / layout algorithm
  and initial-focus semantics: both
  could change how authored pages lay
  out or how the VR keyboard's
  `requestFocus` lands in a field;
  a later survey's / Joe's call, not
  a chrome pin.

## Verification

Harness section 700, 8 checks, 7898
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 699's adjacency checks moved
to the step-646 call that now follows
the accessibility-importance pin.
Whole `verify.sh`: harness PASS
(section 700 all 8) and the Android
compile passed; native 127, NDK gone.
