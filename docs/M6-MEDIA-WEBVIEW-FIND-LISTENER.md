# M6 step 734 — media WebViews pin find listener to null

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `aa1522521d454b1469fd56cb06055df3afa6a28d`
(local `b66e8a12301fff8446e8782d151765184b58b1ad`,
tree `f649eb2161aef655ad199151fde88ff2a8a8ab78`
verified local = remote).

## The gap

Find listener was unset anywhere in
the media source, so nothing refused
a listener that would report
find-in-page results for the container
to code the wearer never chose. The
system UI visibility pin (step 733)
and the focus change pin (step 729)
did not cover it.

## The fix

`lockDownFindListener`
in `AndroidMediaDecoderSource.kt`
pins it to null at creation — the
platform default. It runs on the
standing page (before JavaScript is
enabled, after
`lockDownOnSystemUiVisibilityChangeListener`) and
the throwaway new-window transport,
like the steps 591-733 lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own content: left
  standing deliberately (this pin only
  refuses a find listener for the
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

Harness section 788, 8 checks, 8602
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 787 adjacency moved to the
step-734 call that now follows the
system-ui-visibility pin.
Verify: whole `verify.sh` section
788 PASS (all 8), harness PASS (no
FAIL), Android compile passed, native
127 (NDK gone).
