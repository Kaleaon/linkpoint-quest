# M6 step 806 — media WebViews force layout

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `04084cdc24ba7fbcd108219a52c45d5e168d7fdc`
(local `09f433f78999dec5703415989e07d8adb84d6cd3`,
tree `8cd4dc384decd7ef4a2ed0baf81c5615ba069259`
verified local = remote).

## The gap

Forced layout was unset anywhere in
the media source (0 hits for
`forceLayout` in app/src, tools, and
docs), so nothing refused a preset
layout state the wearer never chose.
A fresh WebView needs no forced
layout and no state is ever restored
here (no `restoreState` call), so
forcing layout before any page loads
cannot change behaviour; the refresh
drawable state pin (step 805) did not
cover it. `View.forceLayout` confirmed
in the android-34 android.jar via
javap (public instance method on
`android.view.View`, inherited by
WebView).

Surveyed and rejected this step:
`clearAnimation` duplicates the
`setAnimation(null)` pin already set;
`CookieManager` cookie removal and
`WebStorage.deleteAllData` would
break first-party media-page
sessions (as in step 790);
`WebView.pauseTimers` is app-global
and would stall every WebView, not
just this one; font families/sizes
and `blockNetworkLoads` stay a later
survey's / Joe's call.

## The fix

`lockDownForceLayout(webView)` in
`AndroidMediaDecoderSource.kt` calls
`webView.forceLayout()`. It runs on
the standing WebView path (before
JavaScript is enabled, after
`lockDownRefreshDrawableState`) and
the throwaway new-window transport
path, like the steps 591-805
lockdowns (idempotent).

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Verification

Harness section 860, 8 checks, 9178
total; `verify.sh` list updated (the
harness file joins the compile
line). Section 859 adjacency moved
to the step-806 call that now
follows the refresh drawable state
pin. Verify whole `verify.sh` —
section 860 PASS (all 8), harness
PASS (no FAIL), Android compile
passed, native 127 (NDK gone).
