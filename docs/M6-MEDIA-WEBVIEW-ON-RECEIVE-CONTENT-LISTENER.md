# M6 step 736 — media WebViews pin receive content listener to null

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `c375377298cb610d1baae1e4627e3670b0db6d04`
(local `4811e6282ec81e31d98d38ae6eebd40080704f58`,
tree `3a0303d8670381817e19085ab2728f929ce5475f`
verified local = remote).

## The gap

Receive content listener was unset
anywhere in the media source, so
nothing refused a listener that would
receive content for the container for
code the wearer never chose. The
picture listener pin (step 735) and
the find listener pin (step 734) did
not cover it.

## The fix

`lockDownOnReceiveContentListener`
in `AndroidMediaDecoderSource.kt`
pins it to null at creation — the
platform default (API 31+; older
runtimes have no such listener). It
runs on the standing page (before
JavaScript is enabled, after
`lockDownPictureListener`) and
the throwaway new-window transport,
like the steps 591-735 lockdowns.
The four harness sections counting
`Build.VERSION_CODES.S` uses moved
from 4 to 5 for the new guard.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own content: left
  standing deliberately (this pin only
  refuses a receive content listener
  for the container).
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

Harness section 790, 8 checks, 8618
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 789 adjacency moved to the
step-736 call that now follows the
picture pin.
Verify: whole `verify.sh` runs —
section 790 PASS (all 8); unrelated
timing failures on early runs, then
the S-guard count fix above; final
whole run harness PASS (no FAIL),
Android compile passed, native 127
(NDK gone).
