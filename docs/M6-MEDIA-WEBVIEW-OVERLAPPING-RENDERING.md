# M6 step 715 — media WebViews pin overlapping rendering on

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `c93b5436d926ff8fcb7693e508cf635006d3857c`
(local `b311b7cf82a2186f0c406bac959a6437e9dbb338`,
tree `4b372b8e667d90347bf5cf090dc9ced70bc20a62`
verified local = remote).

## The gap

Overlapping rendering was unset
anywhere in the media source, so a
theme or platform style setting
`android:forceHasOverlappingRendering`
could force the container to
composite as if nothing in it
overlaps, changing alpha blending
in a way the wearer never chose.
The click-when-disabled pin (step
714) and the alpha / layer-type
pins did not cover it.

## The fix

`lockDownOverlappingRendering`
in `AndroidMediaDecoderSource.kt`
pins it at creation to on, the
platform default. It runs on the
standing page (before JavaScript
is enabled, after
`lockDownAllowClickWhenDisabled`) and
the throwaway new-window
transport, like the steps 591-714
lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- The page's own overlapping
  content: left standing
  deliberately (this pin only
  refuses a theme-supplied
  no-overlap compositing mode on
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

Harness section 769, 8 checks, 8450
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 768 adjacency moved to the
step-715 call that now follows the
click-when-disabled pin.
Whole `verify.sh` — section 769 all
8 PASS on every run; three runs each
hit one unrelated timing failure
(TeleportFinish re-enter; connect
failed re-enter twice), one run was
SIGTERM-interrupted during harness
compile, and the final run reached
harness PASS + Android compile
passed; native 127, NDK gone.
