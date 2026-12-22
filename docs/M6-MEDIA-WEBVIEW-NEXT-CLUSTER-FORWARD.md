# M6 step 660 — media WebViews pin next-cluster-forward

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `d556a66e5311360903f1d346416f7099fa0ff736`
(local `14a754e4ffe32f68a5715b8d52651b1f78107e4a`,
tree `72ee3ad284247eb28442794104d26539ca79c4cb`
verified local = remote).

## The gap

Next-cluster-forward was unset anywhere
in the media source, so a theme or
platform style setting
`android:nextClusterForward` could send
cluster-forward traversal leaving the
media container to an arbitrary view
instead of the platform's own traversal.

## The fix

`lockDownNextClusterForward` in
`AndroidMediaDecoderSource.kt` pins
`nextClusterForwardId` to `View.NO_ID`
(the platform default) at creation. It
runs on the standing page (before
JavaScript is enabled, after
`lockDownFocusedByDefault`) and the
throwaway new-window transport, like
the steps 591-659 lockdowns. Focus
order stays as authored.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied
  cluster-forward target on the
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

Harness section 714, 8 checks, 8010
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 713 adjacency moved to the
step-660 call that now follows the
focused-by-default pin; sections
650-657 `View.NO_ID` counts moved
8 to 9. Whole `verify.sh`: first run
section 714 all 8, failed only on
those stale counts (fixed); rerun
harness PASS (section 714 all 8) and
the Android compile passed; native
127, NDK gone.
