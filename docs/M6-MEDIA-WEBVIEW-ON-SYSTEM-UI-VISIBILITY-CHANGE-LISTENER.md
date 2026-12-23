# M6 step 733 — media WebViews pin system UI visibility change listener to null

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `362dc9e092a7d2833cbd69ef589251f1ff36413a`
(local `7f3ae224074cfc86925c20e1295eae24bd35e1c1`,
tree `378ca8d7b1a5073df5bd10d3bad489468cc52f3f`
verified local = remote).

## The gap

System UI visibility change listener
was unset anywhere in the media
source, so nothing refused a listener
that would report the container's
system UI visibility changes to code
the wearer never chose. The
accessibility delegate pin (step
732) and the focus change listener
pin (step 729) did not cover it.

## The fix

`lockDownOnSystemUiVisibilityChangeListener`
in `AndroidMediaDecoderSource.kt`
pins it to null at creation — the
platform default. It runs on the
standing page (before JavaScript is
enabled, after
`lockDownAccessibilityDelegate`) and
the throwaway new-window transport,
like the steps 591-732 lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own content: left
  standing deliberately (this pin only
  refuses a system UI visibility
  change listener for the container).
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

Harness section 787, 8 checks, 8594
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 786 adjacency moved to the
step-733 call that now follows the
accessibility-delegate pin.
Verify: whole `verify.sh` section
787 PASS (all 8), harness PASS (no
FAIL), Android compile passed, native
127 (NDK gone).
