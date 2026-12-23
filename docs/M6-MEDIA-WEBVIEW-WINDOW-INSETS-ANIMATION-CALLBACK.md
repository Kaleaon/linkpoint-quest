# M6 step 724 — media WebViews pin window insets animation callback to null

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `4a308be52d6a5e560713de9303fda4180a1bf3db`
(local `c8379d224ba0ef73ee155f5643add911fd8d9ea2`,
tree `b4f8e29c23d7abe25380ed1204c727b2abe5e0ca`
verified local = remote).

## The gap

Window insets animation callback was
unset anywhere in the media source, so
nothing refused a callback that would
animate the container with window
insets the wearer never chose. The
view translation callback pin (step
723) and the window insets pin did not
cover it.

## The fix

`lockDownWindowInsetsAnimationCallback`
in `AndroidMediaDecoderSource.kt` pins
it to null at creation — the platform
default (API 30+; older runtimes have
no such callback). It runs on the
standing page (before JavaScript is
enabled, after
`lockDownViewTranslationCallback`) and
the throwaway new-window transport,
like the steps 591-723 lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own content: left
  standing deliberately (this pin only
  refuses a window insets animation
  callback for the container).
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

Harness section 778, 8 checks, 8522
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 777 adjacency moved to the
step-724 call that now follows the
view-translation-callback pin; the
API-30 guard count in the content
capture section rose to two.
Verify whole `verify.sh` — section 778
PASS (all 8), no FAIL, harness PASS,
Android compile passed, native 127
(NDK gone).
