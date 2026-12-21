# M6 step 605 — media WebViews refuse context click

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `fae7c310d78434cd07ab6552ff08bfeed0bc4182`
(local `cfa474b377465f628396211b7ef64c1f3068a6e0`,
tree `b7f706b0c7a211a050ea18a4dc6493724c41827b`
verified local = remote).

## The gap

Steps 598-604 pinned the flat chrome
and platform readers around media-page
interaction: long-press, scrollbars and
overscroll glow, Autofill, content
capture, action-mode menu items, the
text classifier, and platform click
sound / haptics. A context click is a
separate platform path from long-press:
a secondary-button or stylus press can
raise the flat context menu (open link,
save image, copy) over the face
texture. That is flat chrome the wearer
in VR cannot dismiss, and a path for
page content to leave to other apps —
the same class steps 598 and 602
closed for their paths.

## The fix

`lockDownContextClick` in
`AndroidMediaDecoderSource.kt` pins
`isContextClickable = false` and a
consuming `setOnContextClickListener`
on every media WebView this source
creates: the standing page (before
JavaScript is enabled) and the
throwaway new-window transport. Both
are `View` APIs since API 23, so no
guard is needed under minSdk 29.
Taps, drag-scroll, typing, selection
and script work as before; only the
flat context menu is gone. Nothing in
the source calls `showContextMenu` or
registers a context-menu callback.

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

Harness section 659, 8 checks, 7570
total; `verify.sh` list updated (the
harness file joins the compile line).
Whole `verify.sh`: harness PASS
(section 659 all 8 checks),
Android compile passed,
native 127 (NDK gone).
