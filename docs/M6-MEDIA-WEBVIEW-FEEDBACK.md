# M6 step 604 — media WebViews refuse platform click sound and haptics

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `fde4d1292fb93f7330b08e22f236633a22edf9b0`
(local `e016da09cd9163c0b601d07a9aa9f839187d2b1b',
tree `e4410479458f9de7719871775012f01f852b545b`
verified local = remote).

## The gap

Steps 598-603 pinned the flat chrome
and platform readers around media-page
interaction: long-press, scrollbars and
overscroll glow, Autofill, content
capture, action-mode menu items, and
the text classifier. The platform view
feedback defaults were still standing:
`isSoundEffectsEnabled` and
`isHapticFeedbackEnabled` both default
on, so a laser tap — which reaches the
standing WebView as a synthesised touch
— can be answered with the platform
click sound and a haptic pulse. That is
flat-device feedback for an interaction
the wearer made with a controller ray,
on a face everyone nearby sees; the
page did not ask for it and the wearer
cannot attribute it.

## The fix

`lockDownFeedback` in
`AndroidMediaDecoderSource.kt` pins
`isSoundEffectsEnabled = false` and
`isHapticFeedbackEnabled = false` on
every media WebView this source
creates: the standing page (before
JavaScript is enabled) and the
throwaway new-window transport. Both
are `View` properties since API 1, so
no guard is needed under minSdk 29.
Taps, drag-scroll, typing, script and
the page's own audio work as before;
only the platform's click sound and
haptic answer are gone. Nothing in the
source calls `playSoundEffect` or
`performHapticFeedback` itself.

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

Harness section 658, 8 checks, 7562
total; `verify.sh` list updated (the
harness file joins the compile line).
Whole `verify.sh`: harness PASS
(section 658 all 8 checks),
Android compile passed,
native 127 (NDK gone).
