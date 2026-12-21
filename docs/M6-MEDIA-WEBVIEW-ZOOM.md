# M6 step 597 — media WebViews refuse page zoom

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `dbbc530801bbf6ecba882de61edd1ca63871d4a1`
(local `cfd719d1700b70543612a571990436de3e73fcb8`,
tree `f6d115df1c64abd6dc3110528533bea7ce8c43b8`
verified local = remote).

## The gap

Steps 591–596 pinned the media
WebViews' local-access, network-privacy,
form-saving, location/database, cache
and Safe Browsing switches. Zoom was
left riding its defaults:
`setSupportZoom` defaults on. The face
texture is the page at 1:1 and laser
clicks map straight onto it, so a
double-tap the platform synthesises
from rapid clicks could zoom the page
under the wearer and shift every later
click off its target, with no gesture
in VR to zoom back out.

## The fix

`lockDownZoom` in
`AndroidMediaDecoderSource.kt` pins
`setSupportZoom(false)`,
`builtInZoomControls = false` and
`displayZoomControls = false` on every
media WebView this source creates: the
standing page (before JavaScript is
enabled) and the throwaway new-window
transport. The page lays out as before
at 1:1; script, DOM storage and
first-party cookies unchanged.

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

Harness section 651, 8 checks, 7506
total; `verify.sh` list updated (the
harness file joins the compile line).
Whole `verify.sh`: harness PASS,
Android compile passed, native 127
(NDK gone).
