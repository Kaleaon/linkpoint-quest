# M6 step 722 — media WebViews pin content capture session to null

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `1b995073e88b9ad27c332f62e4e12ea7f2e9ed0a`
(local `33412fcf58fff82ea3be25f85512c60acb046022`,
tree `5ffe609ffeb710eae19cee0d4678a8f04e9518cc`
verified local = remote).

## The gap

Content capture session was unset
anywhere in the media source, so
nothing refused a session that would
hand the container's content to a
content capture service the wearer
never chose. The content capture
importance pin (step 601) and the
scroll capture callback pin
(step 721) did not cover it.

## The fix

`lockDownContentCaptureSession` in
`AndroidMediaDecoderSource.kt` pins it
at creation to null, the platform
default (API 29+; older runtimes have
no such session). It runs on the
standing page (before JavaScript is
enabled, after
`lockDownScrollCaptureCallback`) and
the throwaway new-window transport,
like the steps 591-721 lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own content: left
  standing deliberately (this pin only
  refuses a content capture session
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

Harness section 776, 8 checks, 8506
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 775 adjacency moved to the
step-722 call that now follows the
scroll-capture-callback pin.
Verify: first whole `verify.sh`
section 776 PASS (all 8), one
unrelated timing failure (kick
mid-handshake); rerun whole —
harness PASS, Android compile
passed, native 127 (NDK gone).
