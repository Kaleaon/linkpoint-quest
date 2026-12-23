# M6 step 737 — media WebViews pin clip bounds to null

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `0fad6c69d68379ea0ded682e40b7f43d89b9656d`
(local `2b123c6b11257b8a9c98405cb8553076d088dc4d`,
tree `ca92a8f8195a7f4205588cd9933b996b0f276f95`
verified local = remote).

## The gap

Clip bounds were unset anywhere in the
media source, so nothing refused clip
bounds that would crop the container in
a way the wearer never chose. The
receive content listener pin (step 736)
and the picture listener pin (step 735)
did not cover it. (First candidate,
pending credential request, is not in
the API-34 android.jar verify compiles
against — dropped before landing.)

## The fix

`lockDownClipBounds` in
`AndroidMediaDecoderSource.kt` pins
them to null at creation — the platform
default. It runs on the standing page
(before JavaScript is enabled, after
`lockDownOnReceiveContentListener`) and
the throwaway new-window transport,
like the steps 591-736 lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own content: left
  standing deliberately (this pin only
  refuses clip bounds for the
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

Harness section 791, 8 checks, 8626
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 790 adjacency moved to the
step-737 call that now follows the
receive content pin.
Verify: whole `verify.sh` — section 791
PASS (all 8), no FAIL, Android compile
passed, native 127 (NDK gone).
