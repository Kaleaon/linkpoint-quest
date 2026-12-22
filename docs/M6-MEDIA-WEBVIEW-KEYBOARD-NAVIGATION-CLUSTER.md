# M6 step 658 — media WebViews pin keyboard-navigation cluster

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `dd81c0b816acf006e4daf7e18679843dcbd0e539`
(local `da1f21c91c9dfb1f60b887771e31c17aeb7e676e`,
tree `7865f28b9005d03d13ebd6c4b3ff6bd2c71dfab5`
verified local = remote).

## The gap

Keyboard-navigation cluster was unset
anywhere in the media source, so a theme
or platform style setting
`android:keyboardNavigationCluster`
could make the media container a
keyboard navigation cluster and change
cluster traversal around the page.

## The fix

`lockDownKeyboardNavigationCluster` in
`AndroidMediaDecoderSource.kt` pins
`isKeyboardNavigationCluster` to false
(the platform default) at creation. It
runs on the standing page (before
JavaScript is enabled) and the throwaway
new-window transport, like the steps
591-657 lockdowns. Focus order stays as
authored.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied
  keyboard-navigation cluster on the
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

Harness section 712, 8 checks, 7994
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 711 adjacency moved to the
step-658 call that now follows the
next-focus-down pin. Whole `verify.sh`:
first run section 712 all 8, failed
only on two unrelated timing flakes
(connect auto re-enter, kick
mid-handshake); rerun harness PASS and
the Android compile passed; native 127,
NDK gone.
