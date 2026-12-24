# M6 step 758 — media WebViews pin renderer priority policy to important

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `e3a23ce036d26357e93379c91728ede37e5224a2`
(local `17f27545033bb8f219e4abd70215e6c45d3c7d54`,
tree `088704c2a19bc526412a6a9f8f4c198afaf4c1e5`
verified local = remote).

## The gap

Renderer priority policy was unset
anywhere in the media source, so
nothing refused a preset renderer
priority the wearer never chose. The
network availability pin (step 757)
did not cover it.
`setRendererPriorityPolicy` confirmed
in the android-34 android.jar via
javap.

## The fix

`lockDownRendererPriorityPolicy` in
`AndroidMediaDecoderSource.kt` pins
it to `RENDERER_PRIORITY_IMPORTANT`,
not waived when hidden (the platform
default) at creation. It runs on the
standing page (before JavaScript is
enabled, after
`lockDownNetworkAvailable`) and the
throwaway new-window transport, like
the steps 591-757 lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own content: left
  standing deliberately (this pin only
  refuses a preset renderer priority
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

Harness section 812, 8 checks, 8794
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 811 adjacency moved to the
step-758 call that now follows the
network availability pin.
Verify whole `verify.sh` — section
812 PASS (all 8), harness PASS (no
FAIL), Android compile passed, native
127 (NDK gone).
