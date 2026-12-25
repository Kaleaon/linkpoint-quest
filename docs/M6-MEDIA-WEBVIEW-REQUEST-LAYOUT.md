# M6 step 807 — media WebViews request layout

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `63be8035507cbf3d11e028e943f3b2f502756dda`
(local `7b01b173bbc25245185663de5e9fa803edea9e44`,
tree `aa3ed1ff7e5d0c00be150aa37eff25981865d19c`
verified local = remote).

## The gap

Layout request was unset anywhere in
the media source (0 hits for
`requestLayout` in app/src, tools, and
docs), so nothing refused a preset
layout state the wearer never chose.
A fresh WebView needs no layout
request and no state is ever restored
here (no `restoreState` call), so
requesting layout before any page loads
cannot change behaviour; the force
layout pin (step 806) did not
cover it. `View.requestLayout` confirmed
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

`lockDownRequestLayout(webView)` in
`AndroidMediaDecoderSource.kt` calls
`webView.requestLayout()`. It runs on
the standing WebView path (before
JavaScript is enabled, after
`lockDownForceLayout`) and
the throwaway new-window transport
path, like the steps 591-806
lockdowns (idempotent).

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Verification

Harness section 861, 8 checks, 9186
total; `verify.sh` list updated (the
harness file joins the compile
line). Section 860 adjacency moved
to the step-807 call that now
follows the force layout
pin. Verify whole `verify.sh` —
section 861 PASS (all 8), harness
PASS (no FAIL), Android compile
passed, native 127 (NDK gone).
