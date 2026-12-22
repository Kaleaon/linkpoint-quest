# M6 step 650 — media WebViews pin accessibility traversal before

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `293c6eb8c989205a529257c4476db65d59a7c82b`
(local `0a5347b3556bb3d36df050de94cda5afd65b1e1d`,
tree `d9c46303b4340d50e937112ccc0145c05f37005a`
verified local = remote).

## The gap

Accessibility traversal before was
unset anywhere in the media source, so
a theme or platform style setting
`android:accessibilityTraversalBefore`
could reorder accessibility traversal
around the media container ahead of
the page's own order.

## The fix

`lockDownAccessibilityTraversalBefore` in
`AndroidMediaDecoderSource.kt` pins
`accessibilityTraversalBefore` to
`View.NO_ID` (the platform default) at
creation. It runs on the standing page
(before JavaScript is enabled) and the
throwaway new-window transport, like
the steps 591-649 lockdowns. The
page's own traversal order stays as
authored.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied
  traversal-before on the container).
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

Harness section 704, 8 checks, 7930
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 703's adjacency checks moved
to the step-650 call that now follows
the accessibility-live-region pin.
Whole `verify.sh`: harness PASS
(section 704 all 8) and the Android
compile passed; native 127, NDK gone.
