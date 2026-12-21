# M6 step 607 — media WebViews refuse platform darkening

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `5c318ba813b27e95a36268758f1ceff8e22c6a84`
(local `98307efc2ff107b71ef913cea5ff91b90e7d3e96`,
tree `a48653a00a39dbc778b98150a17c167eb60ea946`
verified local = remote).

## The gap

Steps 591-606 pinned the media
WebView's local access, network
privacy, saving, cache, Safe Browsing,
zoom, and the flat menus and readers
around interaction. Page darkening
still rode its platform default:
algorithmic darkening (API 33+) /
force-dark (below it) can recolor a
light page when the headset is in dark
mode. The face texture is the page as
its owner authored it, shown to every
resident looking at the face; a
platform recolor is colors nobody
chose, and can wash out the owner's
own contrast choices.

## The fix

`lockDownDarkening` in
`AndroidMediaDecoderSource.kt` pins
darkening off on every media WebView
this source creates: the standing page
(before JavaScript is enabled) and the
throwaway new-window transport. API 33+
uses `setAlgorithmicDarkeningAllowed
(false)`; below it (minSdk 29) the
deprecated `setForceDark
(FORCE_DARK_OFF)`. A page that themes
itself dark (its own CSS) still does;
only the platform's recolor is gone.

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
- Service-worker registration by media
  pages: no simple platform off switch;
  a later survey's call.

## Verification

Harness section 661, 8 checks, 7586
total; `verify.sh` list updated (the
harness file joins the compile line).
Whole `verify.sh`: harness PASS
(section 661 all 8 checks),
Android compile passed,
native 127 (NDK gone).
