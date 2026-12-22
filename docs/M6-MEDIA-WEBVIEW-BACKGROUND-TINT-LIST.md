# M6 step 681 — media WebViews pin background tint list

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `16a6a935cb428ce8dfc89cd4c5643126e12ec0be`
(local `41e7b5ec792ed6b6709f0c3ab06942a909cc9556`,
tree `28fb6db0314540e0b7f0d479c722bf886fc28866`
verified local = remote).

## The gap

Background tint list was unset anywhere
in the media source, so a theme or
platform style setting
`android:backgroundTint` could tint the
media container the wearer never chose,
even though the background itself is
pinned to null. The scrollbar thumb and
track pins (steps 677-680) did not cover
the container's own tint.

## The fix

`lockDownBackgroundTintList` in
`AndroidMediaDecoderSource.kt` pins
`backgroundTintList = null` at creation.
It runs on the standing page (before
JavaScript is enabled, after
`lockDownHorizontalScrollbarTrackDrawable`)
and the throwaway new-window transport,
like the steps 591-680 lockdowns. The
page's own rendering is untouched.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied tint
  list on the container).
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

Harness section 735, 8 checks, 8178
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 734 adjacency moved to the
step-681 call that now follows the
horizontal track pin, and the older
background section's `.background`
count narrowed to `.background =` so
the tint pin does not trip it. First
whole `verify.sh`: section 735 all 8
PASS, that one background count the
only failure. Second whole
`verify.sh`: section 735 all 8 PASS,
harness PASS, Android compile passed;
native 127, NDK gone.
