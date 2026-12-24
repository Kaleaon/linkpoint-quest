# M6 step 744 — media WebViews pin activated state to false

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `8bed884e56e6a39bba64388142a57e94d5f630a4`
(local `049f17d46da04432d1553d970468afeba9967da8`,
tree `a8db3441713b957d250adea6003b1624be6cae8b`
verified local = remote).

## The gap

Activated state was unset anywhere in
the media source, so nothing refused
an activated container state the
wearer never chose. The
hovered pin (step 743) and the
pressed pin (step 742)
did not cover it. `setActivated`
confirmed in the android-34
android.jar via javap.

## The fix

`lockDownActivated` in
`AndroidMediaDecoderSource.kt` pins
it to false at creation — the
platform default. It runs on the
standing page (before JavaScript is
enabled, after
`lockDownHovered`) and
the throwaway new-window transport,
like the steps 591-743 lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own content: left
  standing deliberately (this pin only
  refuses activated state for the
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
- Text autosizing / layout algorithm:
  could change how authored pages lay
  out; a later survey's / Joe's call,
  not a chrome pin.

## Verification

Harness section 798, 8 checks, 8682
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 797 adjacency moved to the
step-744 call that now follows the
hovered pin.
Verify: whole `verify.sh` — section
798 PASS (all 8), no FAIL, Android
compile passed, native 127 (NDK gone).
