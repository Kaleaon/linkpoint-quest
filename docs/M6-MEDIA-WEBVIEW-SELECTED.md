# M6 step 741 — media WebViews pin selected state to false

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `6bbfec424d68bdf95409fce1d96e023fe77ae12f`
(local `3f0fa78856b58a1d94ae2885f2cd65d33338d7fd`,
tree `9ea1c0ea50a4d32c74b9da44b2eb339bca7697d4`
verified local = remote).

## The gap

Selected state was unset anywhere in
the media source, so nothing refused
a selected container state the
wearer never chose. The
will-not-cache-drawing pin (step 740)
and the will-not-draw pin (step 739)
did not cover it.

## The fix

`lockDownSelected` in
`AndroidMediaDecoderSource.kt` pins
it to false at creation — the
platform default. It runs on the
standing page (before JavaScript is
enabled, after
`lockDownWillNotCacheDrawing`) and
the throwaway new-window transport,
like the steps 591-740 lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own content: left
  standing deliberately (this pin only
  refuses selected state for the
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

Harness section 795, 8 checks, 8658
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 794 adjacency moved to the
step-741 call that now follows the
will-not-cache-drawing pin.
Verify: whole `verify.sh` —
section 795 PASS (all 8), no FAIL,
harness PASS, Android compile
passed, native 127 (NDK gone).
