# M6 step 778 — media WebViews pin text size to platform default

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## The gap

Text size was unset anywhere in the
media source, so nothing refused a
preset text size the wearer never
chose. The layout algorithm pin
(step 777) and the text zoom pin
(step 775) did not cover it.
`setTextSize` and the `TextSize` enum
values confirmed in the android-34
android.jar via javap; 0 existing hits
in the source, tools, or docs.

`NORMAL` is the documented platform
default. `setTextSize` is deprecated
in favour of `setTextZoom` (already
pinned at 100 in step 775, the same
value NORMAL maps to).

## The fix

`lockDownTextSize` in
`AndroidMediaDecoderSource.kt` pins it
to NORMAL (the platform default, with
`@Suppress("DEPRECATION")` like step
777's `setLayoutAlgorithm`) at
creation. It runs on the standing page
(before JavaScript is enabled, after
`lockDownLayoutAlgorithm`) and the
throwaway new-window transport, like
the steps 591-777 lockdowns. The pin
refuses a preset text size the wearer
never chose without changing
behaviour.

Shell-owned only; no trunk change, so
no SEAM entry is owed.

## Safe, left

- The page's own content: left standing
  deliberately (this pin only refuses
  a preset text size for the
  container; media pages keep loading
  as before).
- Font families and sizes: could change
  how authored pages lay out; a later
  survey's / Joe's call, not a chrome
  pin.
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

## Verification

Harness section 832, 8 checks, 8954
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 831 adjacency moved to the
step-778 call that now follows the
layout algorithm pin.
