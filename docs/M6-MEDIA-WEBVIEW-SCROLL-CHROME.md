# M6 step 599 — media WebViews refuse scroll chrome

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `a353885468a56adabf04d32d8763895ce2b0b190`
(local `a31d75c5cb1e855c06500919b0baac2835783048`,
tree `722a020f0e5655606d8d6a47cfd44e9b734797ef`
verified local = remote).

## The gap

Steps 591–598 pinned the media
WebViews' local-access, network-privacy,
form-saving, location/database, cache,
Safe Browsing, zoom and long-press
switches. The scroll chrome was left
riding its defaults (on): the platform
scrollbars and the overscroll edge
glow. The face texture is the page
itself drawn to a bitmap, so a
drag-scroll (step 414) painted a flat
scrollbar thumb over the page edge,
and scrolling past the end painted
the edge glow into the face — flat
chrome with no VR meaning, obscuring
the page for the wearer and for
everyone looking at the face.

## The fix

`lockDownScrollChrome` in
`AndroidMediaDecoderSource.kt` pins
`isHorizontalScrollBarEnabled = false`,
`isVerticalScrollBarEnabled = false`
and `overScrollMode =
View.OVER_SCROLL_NEVER` on every media
WebView this source creates: the
standing page (before JavaScript is
enabled) and the throwaway new-window
transport. Scrolling, taps, typing and
script work as before; only the
platform's scroll chrome is off. A
page's own CSS scrollbars are the
page's business — this pins the
platform chrome, not the page.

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

Harness section 653, 8 checks, 7522
total; `verify.sh` list updated (the
harness file joins the compile line).
Whole `verify.sh`: harness PASS
(7522 checks), Android compile passed,
native 127 (NDK gone).
