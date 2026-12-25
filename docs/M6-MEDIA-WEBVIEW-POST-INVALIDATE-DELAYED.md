# M6 step 814 — media WebViews post invalidate delayed

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `0509049979be96ab7a5c0f1310356f3e40dcc3d1`
(local `81c4232cd2a156e894bac5a4a60829b1c1cc59aa`,
tree `31fa29a875bf90bdb864a8b9f5c61925d60f4e10`
verified local = remote).

## The gap

Post invalidate delayed was unset
anywhere in the media source (0 hits
for `postInvalidateDelayed` in app/src,
tools, and docs), so nothing refused a
preset delayed-redraw state the wearer
never chose. A fresh WebView has drawn
nothing and no state is ever restored
here (no `restoreState` call), so
posting it with zero delay before any
page loads cannot change behaviour; the
post on animation pin (step 813) only
covers the callback queue, not delayed
redraw.
`View.postInvalidateDelayed` confirmed
in the android-34 android.jar via javap
(public instance method on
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

`lockDownPostInvalidateDelayed(webView)`
in `AndroidMediaDecoderSource.kt`
calls `webView.postInvalidateDelayed(0L)`.
It runs on the standing WebView path
(before JavaScript is enabled, after
`lockDownPostOnAnimation`) and the
throwaway new-window transport path,
like the steps 591-813 lockdowns
(idempotent).

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Verification

Harness section 868, 8 checks, 9242
total; `verify.sh` list updated (the
harness file joins the compile
line). Section 867 adjacency moved
to the step-814 call that now
follows the post on animation pin.
Verify whole `verify.sh` — section 868
PASS (all 8), harness PASS (no
FAIL), Android compile passed,
native 127 (NDK gone).
