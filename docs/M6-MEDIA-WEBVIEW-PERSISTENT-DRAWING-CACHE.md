# M6 step 703 — media WebViews pin persistent drawing cache

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `b34d339353414765dac0b653910501c0e303d286`
(local `3c19ba7539cf0e5e21816e29bf9b9fd31773a405`,
tree `87bf44b7a2953a6149c38de2a4ca9c0f7713d5fd`
verified local = remote).

## The gap

Persistent drawing cache was unset
anywhere in the media source, so a
theme or platform style setting
`android:persistentDrawingCache` could
keep container drawing caches in a way
the wearer never chose. The layout
mode pin (step 702) did not cover it.

## The fix

`lockDownPersistentDrawingCache` in
`AndroidMediaDecoderSource.kt` pins it
to scrolling cache at creation (the
platform default). It runs on the
standing page (before JavaScript is
enabled, after `lockDownLayoutMode`)
and the throwaway new-window
transport, like the steps 591-702
lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied
  persistent drawing cache on the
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

Harness section 757, 8 checks, 8354
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 756 adjacency moved to the
step-703 call that now follows the
layout mode pin. Whole `verify.sh`:
first run SIGTERM-interrupted during
Android compile after section 757
passed; second hit one unrelated
timing failure (kick mid-handshake);
third — section 757 all 8 PASS,
harness PASS, Android compile passed;
native 127, NDK gone.
