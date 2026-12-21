# M6 step 598 — media WebViews refuse long-press

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `64c0eaf27a59dd58aebd994f1cf97cfbb008ef38`
(local `428f8e8eb200f0cfc1419dfee3932f647f6806de`,
tree `5eb6148661d9f975d426f5df724bda19d641701f`
verified local = remote).

## The gap

Steps 591–597 pinned the media
WebViews' local-access, network-privacy,
form-saving, location/database, cache,
Safe Browsing and zoom switches.
Long-press was left riding its default
(on). A held trigger is a held touch on
the face page (drag-scroll, step 414),
and a held touch past the platform
timeout is a long-press: text selection
with its handles drawn into the face
texture and an action mode (copy /
share) in a flat window the wearer in
VR cannot see or dismiss. A slow drag
that pauses, or a press held while
reading, could leave the face in that
state with no VR gesture to clear it.

## The fix

`lockDownLongPress` in
`AndroidMediaDecoderSource.kt` pins
`isLongClickable = false` and a
consuming `setOnLongClickListener` on
every media WebView this source creates:
the standing page (before JavaScript is
enabled) and the throwaway new-window
transport. Taps, drag-scroll, typing
and script work as before; only the
platform's long-press selection is off.
A page's own script long-press handlers
still see the touch stream — this pins
the platform selection, not the page.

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

Harness section 652, 8 checks, 7514
total; `verify.sh` list updated (the
harness file joins the compile line).
Whole `verify.sh`: harness PASS
(7514 checks; two earlier runs failed
only on unrelated connect timing
flakes), Android compile passed,
native 127 (NDK gone).
