# M6 step 661 — media WebViews pin view id

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `776213e5c3a02f4f7a85ab85ef21b21afa915ebb`
(local `3a30fd6f47c5f3817a45d5f55acaec641efa1c52`,
tree `696293518f10962d2d230a80b2a456f5764f3bc3`
verified local = remote).

## The gap

View id was unset anywhere in the media
source, so a theme or platform style
setting `android:id` could give the
media container an id that collides
with a focus-traversal target elsewhere
in the viewer.

## The fix

`lockDownViewId` in
`AndroidMediaDecoderSource.kt` pins
`id` to `View.NO_ID` (the platform
default) at creation. It runs on the
standing page (before JavaScript is
enabled, after
`lockDownNextClusterForward`) and the
throwaway new-window transport, like
the steps 591-660 lockdowns. Focus
order stays as authored.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied id on
  the container).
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

Harness section 715, 8 checks, 8018
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 714 adjacency moved to the
step-661 call that now follows the
next-cluster-forward pin; sections
650-657 `View.NO_ID` counts moved
9 to 10. Whole `verify.sh`: harness
PASS (section 715 all 8) and the
Android compile passed; native 127,
NDK gone.
