# M6 step 810 — media WebViews request apply insets

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `ac9c70ab3ab2a20ebc07f02271cda644ddaa9ca5`
(local `c107a7805d8b3f5ca1083bac193251f442594e36`,
tree `d97b99866bef8a1bd85ffd4abd0020c79d393abb`
verified local = remote).

## The gap

Insets application was unset anywhere in
the media source (0 hits for
`requestApplyInsets` in app/src, tools,
and docs), so nothing refused a preset
insets state the wearer never chose.
A fresh WebView has no pending insets
dispatch and no state is ever restored
here (no `restoreState` call), so
requesting insets application before
any page loads cannot change
behaviour; the invalidate pin (step
809) only marks the view dirty for
redraw and did not cover insets.
`View.requestApplyInsets` confirmed in
the android-34 android.jar via javap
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

`lockDownRequestApplyInsets(webView)` in
`AndroidMediaDecoderSource.kt` calls
`webView.requestApplyInsets()`. It runs
on the standing WebView path (before
JavaScript is enabled, after
`lockDownInvalidate`) and the
throwaway new-window transport path,
like the steps 591-809 lockdowns
(idempotent).

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Verification

Harness section 864, 8 checks, 9210
total; `verify.sh` list updated (the
harness file joins the compile
line). Section 863 adjacency moved
to the step-810 call that now
follows the invalidate pin. Verify
whole `verify.sh` — section 864
PASS (all 8), harness PASS (no
FAIL), Android compile passed,
native 127 (NDK gone).
