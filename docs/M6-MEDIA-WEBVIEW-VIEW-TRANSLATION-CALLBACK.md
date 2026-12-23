# M6 step 723 — media WebViews clear view translation callback

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `dcf9299792f5bd849d320682b4b22722726896f3`
(local `509d1eeead14e19b4548e3781c698a93c5d3250f`,
tree `80da0fa3dab82d20ad9b5aab8e8213b4201109cb`
verified local = remote).

## The gap

View translation callback was unset
anywhere in the media source, so
nothing refused a callback that would
hand the container's content to a
translation service the wearer never
chose. The content capture session
pin (step 722) and the scroll capture
callback pin (step 721) did not
cover it.

## The fix

`lockDownViewTranslationCallback` in
`AndroidMediaDecoderSource.kt` clears
it at creation — no callback, the
platform default (API 31+; older
runtimes have no such callback; the
setter rejects null in the Kotlin
stubs, so the clear verb is the pin).
It runs on the standing page (before
JavaScript is enabled, after
`lockDownContentCaptureSession`) and
the throwaway new-window transport,
like the steps 591-722 lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own content: left
  standing deliberately (this pin only
  refuses a view translation callback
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

Harness section 777, 8 checks, 8514
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 776 adjacency moved to the
step-723 call that now follows the
content-capture-session pin; the
API-31 guard counts in sections
713/714/721 rose to four.
Verify: first whole `verify.sh`
section 777 PASS (all 8), Android
compile failed on the null setter
(non-null stub type) — replaced with
`clearViewTranslationCallback()`;
rerun whole — harness PASS (no FAIL),
Android compile passed, native 127
(NDK gone).
