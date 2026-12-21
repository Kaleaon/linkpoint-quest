# M6 step 602 — media WebViews refuse text-selection action-mode menu items

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `7108ada3844bc8e813d9834809d4b7109086a5af`
(local `f7469177e7910db53bcb794052ae201934f0962c`,
tree `f255df07d4da3c14c5c8940c33fb890051d32ef6`
verified local = remote).

## The gap

Step 598 refused long-press on the
media WebViews. Text selection can
still be reached without it: a
double-tap word select, or keyboard
selection in a field the wearer is
typing into via the VR keyboard. The
selection's flat action mode then
offers Share, Web Search and Process
Text — flat chrome the wearer in VR
cannot see properly or dismiss, and a
path for page text, or text the wearer
typed into an object-owner page, to
leave to other apps. The action-mode
menu items rode their platform default
(all offered).

## The fix

`lockDownActionModeMenu` in
`AndroidMediaDecoderSource.kt` pins
`disabledActionModeMenuItems` to
`WebSettings.MENU_ITEM_SHARE or
WebSettings.MENU_ITEM_WEB_SEARCH or
WebSettings.MENU_ITEM_PROCESS_TEXT`
on every media WebView this source
creates: the standing page (before
JavaScript is enabled) and the
throwaway new-window transport. There
is no `MENU_ITEM_ALL` constant in the
platform stub (checked against the SDK
android.jar, API 34/36/37); Share (1),
Web Search (2) and Process Text (4)
are the whole item set, so the bitwise
combination is "all". The switch is
API 24+, under minSdk 29, so no guard
is needed. Selection itself, taps,
drag-scroll, typing and script work as
before; only the action-mode menu
items are gone.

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

Harness section 656, 8 checks, 7546
total; `verify.sh` list updated (the
harness file joins the compile line).
Whole `verify.sh`: harness PASS
(7546 checks), Android compile passed,
native 127 (NDK gone).
