# M6 step 761 — media WebViews pin transition visibility visible

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `e930a97b94b6f503f66a674189c6e2cf44785c4a`
(local `d01ea099ff2bb2e395abe9b8929a9a7d012f67b5`,
tree `b8b5b69bd1eb270fd13b4a6ea699a2846f22632e`
verified local = remote).

## The gap

Transition visibility was unset
anywhere in the media source, so
nothing refused a preset
transition-hidden container the wearer
never chose. The vertical scrollbar
overlay pin (step 760) and the existing
visibility pin did not cover it.
`setTransitionVisibility` confirmed
in the android-34 android.jar via
javap.

## The fix

`lockDownTransitionVisibility` in
`AndroidMediaDecoderSource.kt` pins
it to `View.VISIBLE` (the platform
default) at creation, via the direct
setter — the Kotlin property form does
not resolve on `WebView`. It runs on
the standing page (before JavaScript
is enabled, after
`lockDownVerticalScrollbarOverlay`) and
the throwaway new-window transport,
like the steps 591-760 lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own content: left
  standing deliberately (this pin only
  refuses a preset transition-hidden
  state for the container).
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

Harness section 815, 8 checks, 8818
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 814 adjacency moved to the
step-761 call that now follows the
vertical scrollbar overlay pin.
Verify whole `verify.sh` — first run
SIGTERM during the harness (no FAIL
seen); second run section 815 PASS
(all 8), then Android compile failed
on the Kotlin property form (fixed to
the direct setter, harness needle
updated); third run harness PASS (no
FAIL, section 815 all 8), Android
compile passed, native 127 (NDK gone).
