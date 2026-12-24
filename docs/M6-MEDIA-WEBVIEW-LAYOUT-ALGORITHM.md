# M6 step 777 — media WebViews pin layout algorithm to platform default

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `3ec025f990e1c560751df23ec28b1f89d2622979`
(local `e242bfe13edef87559ad796dfa6af9d08186944e`,
tree `2275d44b6f2132694c4d2794435c521b0c94dab6`
verified local = remote).

## The gap

Layout algorithm was unset anywhere in
the media source, so nothing refused a
preset layout algorithm the wearer
never chose. The default zoom pin
(step 776) and the zoom pins did not
cover it. `setLayoutAlgorithm` and the
`LayoutAlgorithm` enum values confirmed
in the android-34 android.jar via
javap; 0 existing hits in the source,
tools, or docs.

Premise correction: the documented
platform default is
`LayoutAlgorithm.NARROW_COLUMNS`
(AOSP WebSettings javadoc + Chromium
AwSettings field init), NOT
`TEXT_AUTOSIZING`. `NARROW_COLUMNS`
is deprecated/obsolete since API 19.

## The fix

`lockDownLayoutAlgorithm` in
`AndroidMediaDecoderSource.kt` pins it
to NARROW_COLUMNS (the true platform
default, with `@Suppress("DEPRECATION")`
like step 776's `setDefaultZoom`) at
creation. It runs on the standing page
(before JavaScript is enabled, after
`lockDownDefaultZoom`) and the
throwaway new-window transport, like
the steps 591-776 lockdowns. The pin
refuses a preset layout algorithm the
wearer never chose without changing
behaviour.

Shell-owned only; no trunk change, so
no SEAM entry is owed.

## Safe, left

- The page's own content: left standing
  deliberately (this pin only refuses
  a preset layout algorithm for the
  container; media pages keep loading
  as before).
- `TEXT_AUTOSIZING` / `NORMAL`: would
  be behaviour choices (they change how
  authored pages lay out), not a
  platform-default pin; Joe's call.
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
- Font families and sizes: could change
  how authored pages lay out; a later
  survey's / Joe's call, not a chrome
  pin.

## Verification

Harness section 831, 8 checks, 8946
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 830 adjacency moved to the
step-777 call that now follows the
default zoom pin.
Verify whole `verify.sh` — section 831
PASS (all 8), harness PASS (no FAIL),
Android compile passed, native 127
(NDK gone).
