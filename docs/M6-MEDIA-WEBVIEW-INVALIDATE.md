# M6 step 809 — media WebViews invalidate

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `5e17f7a1944f4b74032575a1e1fa08f495cf0349`
(local `5166728ba4f7ab467731caa6e86ebee585f9e86b`,
tree `182c3be96cad74ea6ceec25b36b52af975fbf172`
verified local = remote).

## The gap

Immediate redraw was unset anywhere in
the media source (0 hits for the exact
`invalidate()` call in app/src, tools,
and docs), so nothing refused a preset
redraw state the wearer never chose.
A fresh WebView needs no immediate
redraw and no state is ever restored
here (no `restoreState` call), so
invalidating before any page loads
cannot change behaviour; the post
invalidate pin (step 808) only posts
a redraw to the message queue and did
not cover the immediate form.
`View.invalidate` confirmed in the
android-34 android.jar via javap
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

`lockDownInvalidate(webView)` in
`AndroidMediaDecoderSource.kt` calls
`webView.invalidate()`. It runs on
the standing WebView path (before
JavaScript is enabled, after
`lockDownPostInvalidate`) and
the throwaway new-window transport
path, like the steps 591-808
lockdowns (idempotent).

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Verification

Harness section 863, 8 checks, 9202
total; `verify.sh` list updated (the
harness file joins the compile
line). Section 862 adjacency moved
to the step-809 call that now
follows the post invalidate
pin. Verify whole `verify.sh` —
section 863 PASS (all 8), harness
PASS (no FAIL), Android compile
passed, native 127 (NDK gone).
