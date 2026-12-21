# M6 step 612 — media WebViews refuse instance-state saving

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `39c0c5a6c6594a763ca78847b30b749fb22282d6`
(local `d707fd1fd008a919adff2b6c78062b021cb0a25f`,
tree `08723520179961171610b3306c0067c94cb10d4f`
verified local = remote).

## The gap

Steps 591-611 pinned the media page's
storage, chrome and debugging surfaces,
but view instance-state saving rode its
default (`isSaveEnabled` /
`isSaveFromParentEnabled`, both true).
A hierarchy state freeze — the activity
being backgrounded or recreated — could
parcel the page's saved state, its
back/forward history included, into the
activity instance-state bundle: a copy
of where the wearer has been on an
object owner's page, kept by a path
nothing here ever restores. No
`saveState` / `restoreState` call exists
in the shell; the media lifecycle is
managed by the decoder source itself.

## The fix

`lockDownStateSaving` in
`AndroidMediaDecoderSource.kt` pins
`isSaveEnabled = false` and
`isSaveFromParentEnabled = false`. It
runs on the standing page (before
JavaScript is enabled) and the throwaway
new-window transport, like the steps
591-611 lockdowns. The page, its history
buttons, taps and typing work as before;
only the platform's state-freeze copy is
refused.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Trunk `Caps.fetch` reply parse:
  vendored, a SEAM divergence if taken;
  the step-588 shell filter is the check.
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
- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately.
- Text autosizing / layout algorithm
  and initial-focus semantics: both
  could change how authored pages lay
  out or how the VR keyboard's
  `requestFocus` lands in a field;
  a later survey's / Joe's call, not
  a chrome pin.

## Verification

Harness section 666, 8 checks, 7626
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 665's adjacency checks moved
to the step-612 call that now follows
the focus-highlight pin. Whole
`verify.sh`: harness PASS (section 666
all 8 checks; two earlier runs each
failed one unrelated connect timing
check, a third was SIGTERM'd during
harness compile), Android compile
passed, native 127 (NDK gone).
