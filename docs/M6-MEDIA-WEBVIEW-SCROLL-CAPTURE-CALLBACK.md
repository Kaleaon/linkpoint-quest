# M6 step 721 — media WebViews pin scroll capture callback to null

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `47a3008b20c9c4ac6d6f20725157715e82dfd99b`
(local `98883ab742b3ecb93bef61bcaa5c1e5b15de40b1`,
tree `292eed0db2ecaeec6f82b31be642376ba86e62e0`
verified local = remote).

## The gap

Scroll capture callback was unset
anywhere in the media source, so
nothing refused a callback that would
hand the container's scrolled content
to scroll capture the wearer never
chose. The scroll capture hint pin
(step 713) and the handwriting
delegator callback pin (step 720) did
not cover it.

## The fix

`lockDownScrollCaptureCallback` in
`AndroidMediaDecoderSource.kt` pins it
at creation to null, the platform
default (API 31+; older runtimes have
no such callback). It runs on the
standing page (before JavaScript is
enabled, after
`lockDownHandwritingDelegatorCallback`)
and the throwaway new-window
transport, like the steps 591-720
lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own scrolling: left
  standing deliberately (this pin only
  refuses a scroll capture callback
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

Harness section 775, 8 checks, 8498
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 774 adjacency moved to the
step-721 call that now follows the
handwriting-delegator-callback pin,
and the sections 767/714 API-31 guard
counts rose to three.
Verify whole `verify.sh` — section
775 all 8 PASS, no FAIL, Android
compile passed; native 127, NDK gone.
