# M6 step 815 — media WebViews compute scroll

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `a5723638f2978965243c07e85924a1a4b46bc077`
(local `193d1f22ebd735d2b61961326ef6e013f975ab7f`,
tree `73a7c4455da688b46ccec8ca18427f8507092289`
verified local = remote).

## The gap

Compute scroll was unset anywhere in
the media source (0 hits for
`computeScroll` in app/src, tools, and
docs), so nothing refused a preset
scroll state the wearer never chose.
A fresh WebView has no scroll in
flight and no state is ever restored
here (no `restoreState` call), so
computing it before any page loads
cannot change behaviour; the post
invalidate delayed pin (step 814)
only covers delayed redraw, not
scroll computation.
`WebView.computeScroll` confirmed in
the android-34 android.jar via javap
(public instance method on
`android.webkit.WebView`, overriding
`android.view.View`).

Surveyed and rejected this step:
`post` / `postDelayed` already run on
the media handler in this source (not
unset); `removeCallbacks`,
`unscheduleDrawable`, and
`clearChildFocus` each take an
argument naming the thing to clear;
`awakenScrollBars` is protected;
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

`lockDownComputeScroll(webView)`
in `AndroidMediaDecoderSource.kt`
calls `webView.computeScroll()`.
It runs on the standing WebView path
(before JavaScript is enabled, after
`lockDownPostInvalidateDelayed`) and
the throwaway new-window transport
path, like the steps 591-814
lockdowns (idempotent).

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Verification

Harness section 869, 8 checks, 9250
total; `verify.sh` list updated (the
harness file joins the compile
line). Section 868 adjacency moved
to the step-815 call that now
follows the post invalidate delayed
pin. Verify whole `verify.sh` —
section 869 PASS (all 8); first run
one unrelated connect failure
(GetMesh fallback), rerun harness
PASS (no FAIL), Android compile
passed, native 127 (NDK gone).
