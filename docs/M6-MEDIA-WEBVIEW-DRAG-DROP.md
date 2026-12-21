# M6 step 606 — media WebViews refuse drag-and-drop

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `351eba66b9a0292a2d82d2d3d12faa11a18a5e3a`
(local `f2f9da23775eece046108fcce77638c48d47d637`,
tree `0e88403f3636948acd0a6cb2a02b723eac1571d1`
verified local = remote).

## The gap

Steps 598-605 pinned the flat chrome
and platform readers around media-page
interaction: long-press, scrollbars and
overscroll glow, Autofill, content
capture, action-mode menu items, the
text classifier, platform click sound /
haptics, and context click. Platform
drag-and-drop is a separate path: a
drag started in the page (selected
text, a link, an image) can carry page
content out to other apps, and a drop
from outside can inject content into
the page. Neither has a VR surface
here — the wearer interacts by laser
tap, drag-scroll and the VR keyboard.

## The fix

`lockDownDragDrop` in
`AndroidMediaDecoderSource.kt` pins a
refusing `setOnDragListener` (returning
false, so `ACTION_DRAG_STARTED` ends
the drag for the view) on every media
WebView this source creates: the
standing page (before JavaScript is
enabled) and the throwaway new-window
transport. `View.setOnDragListener` is
API 11+, so no guard is needed under
minSdk 29. Taps, drag-scroll, typing,
selection and script work as before;
only platform drag-and-drop is gone.
Nothing in the source starts a drag.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Trunk `Caps.fetch` reply parse:
  vendored, a SEAM divergence if taken;
  the step-588 shell filter is the check.
- First-party cookie / DOM-storage
  persistence across faces: a later
  survey's call (clearing would break
  media-page sessions).

## Verification

Harness section 660, 8 checks, 7578
total; `verify.sh` list updated (the
harness file joins the compile line).
Whole `verify.sh`: harness PASS
(section 660 all 8 checks; one
unrelated TeleportFinish timing
check failed on the first run and
passed on the re-run),
Android compile passed,
native 127 (NDK gone).
