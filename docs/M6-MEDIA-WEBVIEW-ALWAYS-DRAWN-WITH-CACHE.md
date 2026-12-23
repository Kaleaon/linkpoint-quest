# M6 step 708 — media WebViews pin always drawn with cache

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `492e60b7948ecfda318d29841408e19040ca397e`
(local `3edb7df364d5ca86ea1b973555740a97ea05a6ed`,
tree `64ecd0ae07228fa956c11feeb88371adacfd4d33`
verified local = remote).

## The gap

Always drawn with cache was
unset anywhere in the media source,
so a theme or platform style setting
`android:alwaysDrawnWithCache`
could stop the container always
drawing its children with their
drawing cache in a way the
wearer never chose. The drawing
cache enabled pin
(step 707) did not
cover it.

## The fix

`lockDownAlwaysDrawnWithCache`
in `AndroidMediaDecoderSource.kt`
pins it enabled at creation
(the platform default). It runs on
the standing page (before JavaScript
is enabled, after
`lockDownDrawingCacheEnabled`) and
the throwaway new-window transport,
like the steps 591-707 lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied
  always-drawn-with-cache setting on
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

Harness section 762, 8 checks, 8394
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 761 adjacency moved to the
step-708 call that now follows the
drawing cache enabled
pin. Whole
`verify.sh` (first run: section 762
PASS, one unrelated GetMesh-fallback
timing failure; rerun — section 762 all 8 PASS,
no FAIL, harness PASS, Android
compile passed; native 127, NDK gone.
