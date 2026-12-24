# M6 step 738 — media WebViews pin system gesture exclusion rects to empty

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `f7efc2faf1ff3c7e180ea11418ab2df00962028f`
(local `3ac3219da606f418499b32e24f7d358f0b15dff6`,
tree `b6bb88251e395e238ea82a407208c44fbd866d4c`
verified local = remote).

## The gap

System gesture exclusion rects were
unset anywhere in the media source, so
nothing refused rects claiming system
gestures for the container in a way
the wearer never chose. The clip
bounds pin (step 737) and the receive
content listener pin (step 736) did
not cover it.

## The fix

`lockDownSystemGestureExclusionRects`
in `AndroidMediaDecoderSource.kt` pins
them to empty at creation — the
platform default (API 29+ guard; older
runtimes have no such rects). It runs
on the standing page (before
JavaScript is enabled, after
`lockDownClipBounds`) and the
throwaway new-window transport, like
the steps 591-737 lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own content: left
  standing deliberately (this pin only
  refuses gesture exclusion rects for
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

Harness section 792, 8 checks, 8634
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 791 adjacency moved to the
step-738 call that now follows the
clip bounds pin; the content-capture
section's API-29 guard count rose to
two.
Verify: whole `verify.sh` — section 792
PASS (all 8), no FAIL, Android compile
passed, native 127 (NDK gone).
