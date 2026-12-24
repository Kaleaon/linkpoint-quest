# M6 step 759 — media WebViews pin horizontal scrollbar overlay off

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `16552b2bbf0dd804b76e78562605a69a1f791196`
(local `ead06d40575d2769e8c14b70f992b1e0f0e5abda`,
tree `88758ca20ea261992688e78bd7f38694f5dd7b5e`
verified local = remote).

## The gap

Horizontal scrollbar overlay was unset
anywhere in the media source, so
nothing refused a preset overlay
scrollbar the wearer never chose. The
renderer priority policy pin (step 758)
did not cover it.
`setHorizontalScrollbarOverlay` confirmed
in the android-34 android.jar via
javap.

## The fix

`lockDownHorizontalScrollbarOverlay` in
`AndroidMediaDecoderSource.kt` pins
it off (the platform default) at
creation. It runs on the
standing page (before JavaScript is
enabled, after
`lockDownRendererPriorityPolicy`) and the
throwaway new-window transport, like
the steps 591-758 lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own content: left
  standing deliberately (this pin only
  refuses a preset overlay scrollbar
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

Harness section 813, 8 checks, 8802
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 812 adjacency moved to the
step-759 call that now follows the
renderer priority policy pin.
Verify whole `verify.sh` — section
813 PASS (all 8), harness PASS (no
FAIL), Android compile passed, native
127 (NDK gone).
