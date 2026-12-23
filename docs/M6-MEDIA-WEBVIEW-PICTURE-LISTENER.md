# M6 step 735 — media WebViews pin picture listener to null

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `b5639d85b709e19bbdfd0898e8cbfce2824bb1bd`
(local `1a9b9708ba779cdffce334cc43201161661ad3a3`,
tree `8c150044574a57e8667c58601b3f575d1a2fce6c`
verified local = remote).

## The gap

Picture listener was unset anywhere in
the media source, so nothing refused
a listener that would report a new
picture for the container to code the
wearer never chose. The find listener
pin (step 734) and the system UI
visibility pin (step 733) did not
cover it.

## The fix

`lockDownPictureListener`
in `AndroidMediaDecoderSource.kt`
pins it to null at creation — the
platform default. It runs on the
standing page (before JavaScript is
enabled, after
`lockDownFindListener`) and
the throwaway new-window transport,
like the steps 591-734 lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own content: left
  standing deliberately (this pin only
  refuses a picture listener for the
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

Harness section 789, 8 checks, 8610
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 788 adjacency moved to the
step-735 call that now follows the
find pin.
Verify: first whole `verify.sh`
section 789 PASS (all 8), one
unrelated timing failure (teleport
listeners); rerun whole — harness
PASS (no FAIL), Android compile
passed, native 127 (NDK gone).
