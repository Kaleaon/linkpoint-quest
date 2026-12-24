# M6 step 760 — media WebViews pin vertical scrollbar overlay off

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `b8f6dc9b856d79e3fde04916952b4e4d6fa14c66`
(local `e19a91b2179c8ab4647c5b24c59f215ec5110ced`,
tree `999bf5220c93168eb317ace508b91ce60329de34`
verified local = remote).

## The gap

Vertical scrollbar overlay was unset
anywhere in the media source, so
nothing refused a preset overlay
scrollbar the wearer never chose. The
horizontal scrollbar overlay pin (step 759)
did not cover it.
`setVerticalScrollbarOverlay` confirmed
in the android-34 android.jar via
javap.

## The fix

`lockDownVerticalScrollbarOverlay` in
`AndroidMediaDecoderSource.kt` pins
it off (the platform default) at
creation. It runs on the
standing page (before JavaScript is
enabled, after
`lockDownHorizontalScrollbarOverlay`) and the
throwaway new-window transport, like
the steps 591-759 lockdowns.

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

Harness section 814, 8 checks, 8810
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 813 adjacency moved to the
step-760 call that now follows the
horizontal scrollbar overlay pin.
Verify whole `verify.sh` — section
814 PASS (all 8); first run one
unrelated timing failure (texture
fetcher), rerun harness PASS (no
FAIL), Android compile passed, native
127 (NDK gone).
