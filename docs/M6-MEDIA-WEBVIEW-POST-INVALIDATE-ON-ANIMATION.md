# M6 step 812 — media WebViews post invalidate on animation

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `71ec8812c911a88ea6d0af35f75bf75e30f56442`
(local `6c2d4a1ca558876594954947c6538f9ef197540c`,
tree `4e3abccb11f87f3fe48498d33e0385d54515bb77`
verified local = remote).

## The gap

Post invalidate on animation was unset
anywhere in the media source (0 hits for
`postInvalidateOnAnimation` in app/src,
tools, and docs), so nothing refused a
preset redraw state the wearer never
chose. A fresh WebView has drawn nothing
and no state is ever restored here (no
`restoreState` call), so posting it
before any page loads cannot change
behaviour; the bring to front pin (step
811) only covers z-order and the post
invalidate pin (step 808) did not cover
the animation-frame form.
`View.postInvalidateOnAnimation`
confirmed in the android-34 android.jar
via javap (public instance method on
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

`lockDownPostInvalidateOnAnimation(webView)`
in `AndroidMediaDecoderSource.kt` calls
`webView.postInvalidateOnAnimation()`.
It runs on the standing WebView path
(before JavaScript is enabled, after
`lockDownBringToFront`) and the
throwaway new-window transport path,
like the steps 591-811 lockdowns
(idempotent).

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Verification

Harness section 866, 8 checks, 9226
total; `verify.sh` list updated (the
harness file joins the compile
line). Section 865 adjacency moved
to the step-812 call that now
follows the bring to front pin.
Verify whole `verify.sh` — section 866
PASS (all 8), harness PASS (no
FAIL), Android compile passed,
native 127 (NDK gone).
