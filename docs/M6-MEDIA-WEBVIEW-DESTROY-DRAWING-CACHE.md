# M6 step 800 — media WebViews destroy drawing cache

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `1c5ec83471f2296b545385687887b590b05ac6ed`
(local `9c8e1cf513179c6e15f059236e329e9806303166`,
tree `b0a52ec26089a34aa93498d11b687c2149bc2f30`
verified local = remote).

## The gap

Drawing-cache destruction was unset
anywhere in the media source
(0 hits for `destroyDrawingCache`
in app/src, tools and docs), so
nothing refused a preset drawing
cache the wearer never chose. A
fresh WebView has no drawing cache
and no state is ever restored here
(no `restoreState` call), so
destroying before any page loads
cannot change behaviour;
drawing-cache-enabled is already
pinned off and the release pointer
capture pin (step 799) did not cover
a preset cache.
`View.destroyDrawingCache`
confirmed in the android-34
android.jar via javap (public
instance method on
`android.view.View`).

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

`lockDownDestroyDrawingCache(webView)`
in `AndroidMediaDecoderSource.kt`
calls `webView.destroyDrawingCache()`.
It runs on the standing WebView
path (before JavaScript is enabled,
after `lockDownReleasePointerCapture`)
and the throwaway new-window
transport path, like the steps
591-799 lockdowns (idempotent).

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Verification

Harness section 854, 8 checks, 9130
total; `verify.sh` list updated (the
harness file joins the compile
line). Section 853 adjacency moved
to the step-800 call that now
follows the release pointer capture
pin.
Verify whole `verify.sh` — section 854
PASS (all 8), harness PASS (no FAIL),
Android compile passed, native 127
(NDK gone).
