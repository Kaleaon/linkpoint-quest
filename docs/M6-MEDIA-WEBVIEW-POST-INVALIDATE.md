# M6 step 808 — media WebViews post invalidate

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `9f65b9d6dc35c17299813d1fd0fd4f015de2c68d`
(local `7ba7210337e1e56f762605b936da8eb360873d9a`,
tree `a20c0ff4dfd98842a58c4849250dab292e5ab035`
verified local = remote).

## The gap

Posted redraw was unset anywhere in
the media source (0 hits for
`postInvalidate` in app/src, tools, and
docs), so nothing refused a preset
redraw state the wearer never chose.
A fresh WebView needs no posted
redraw and no state is ever restored
here (no `restoreState` call), so
posting redraw before any page loads
cannot change behaviour; the request
layout pin (step 807) did not
cover it. `View.postInvalidate` confirmed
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

`lockDownPostInvalidate(webView)` in
`AndroidMediaDecoderSource.kt` calls
`webView.postInvalidate()`. It runs on
the standing WebView path (before
JavaScript is enabled, after
`lockDownRequestLayout`) and
the throwaway new-window transport
path, like the steps 591-807
lockdowns (idempotent).

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Verification

Harness section 862, 8 checks, 9194
total; `verify.sh` list updated (the
harness file joins the compile
line). Section 861 adjacency moved
to the step-808 call that now
follows the request layout
pin. Verify whole `verify.sh` —
section 862 PASS (all 8), harness
PASS (no FAIL), Android compile
passed, native 127 (NDK gone).
