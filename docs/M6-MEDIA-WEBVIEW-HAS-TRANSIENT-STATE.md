# M6 step 745 — media WebViews pin transient state to false

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `31e8e7bbe857dd02efcba127ca6e426003ab5127`
(local `8a397431e09f40a2479e9930fb758f92f4eb4125`,
tree `1791dd62a68641d5b73efda4ba179f036bdb53cc`
verified local = remote).

## The gap

Transient state was unset anywhere in
the media source, so nothing refused a
transient container state the
wearer never chose. The
activated pin (step 744) and the
hovered pin (step 743)
did not cover it. `setHasTransientState`
confirmed in the android-34
android.jar via javap (the getter
`hasTransientState()` makes it a
function in Kotlin, not a property,
so the setter is called directly).

## The fix

`lockDownHasTransientState` in
`AndroidMediaDecoderSource.kt` pins
it to false at creation — the
platform default. It runs on the
standing page (before JavaScript is
enabled, after
`lockDownActivated`) and
the throwaway new-window transport,
like the steps 591-744 lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own content: left
  standing deliberately (this pin only
  refuses transient state for the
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

Harness section 799, 8 checks, 8690
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 798 adjacency moved to the
step-745 call that now follows the
activated pin.
Verify: whole `verify.sh` — section
799 PASS (all 8), no FAIL, Android
compile passed, native 127 (NDK gone).
First runs: the Kotlin property form
failed Android compile and the first
harness count missed the setter's
capital H; both fixed, final run clean.
