# M6 step 682 — media WebViews pin foreground tint list

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `8a1a5394d3b50a868d951ff5a503710717d4506b`
(local `a06fcdaa764783fd607c603f410dd41b8078cdbe`,
tree `ce51d4d3986e90ec11bb684338c077e0f31295a9`
verified local = remote).

## The gap

Foreground tint list was unset anywhere
in the media source, so a theme or
platform style setting
`android:foregroundTint` could tint the
media container the wearer never chose,
even though the foreground itself is
pinned to null. The background tint
list pin (step 681) did not cover the
foreground's own tint.

## The fix

`lockDownForegroundTintList` in
`AndroidMediaDecoderSource.kt` pins
`foregroundTintList = null` at creation.
It runs on the standing page (before
JavaScript is enabled, after
`lockDownBackgroundTintList`)
and the throwaway new-window transport,
like the steps 591-681 lockdowns. The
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

Harness section 736, 8 checks, 8186
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 735 adjacency moved to the
step-682 call that now follows the
background tint pin, and the older
foreground section's `.foreground`
count narrowed to `.foreground =` so
the tint pin does not trip it. Whole
`verify.sh`: section 736 all 8 PASS,
harness PASS, Android compile passed;
native 127, NDK gone.
