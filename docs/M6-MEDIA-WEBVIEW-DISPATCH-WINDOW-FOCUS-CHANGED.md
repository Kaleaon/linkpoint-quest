# M6 step 827 — media WebViews dispatch window focus unfocused

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `28841e96b2e913a088901a90588f3a7b2760424c`
(local `74b8121c3353e4870cb7c5d7c9b5f7e922571ae8`,
tree `2f1fab4e49747d2dbfc3f593d0b03dbaeade9114`
verified local = remote).

## The gap

Window-focus dispatch was unset
anywhere in the media source (only
rejected mentions in earlier docs), so
nothing refused a preset
window-focused dispatch the wearer
never chose. A fresh WebView is not
attached to a window and no state is
ever restored here (no
`restoreState` call), so dispatching
false before any page loads cannot
change behaviour; the window-focus
pin (step 826) only covers the direct
report, not the dispatch path.
`View.dispatchWindowFocusChanged`
confirmed in the android-34 android.jar
via javap (public instance method on
`android.view.View`;
`onAttachedToWindow` and
`onDetachedFromWindow` are protected).

Surveyed and rejected this step:
those protected methods;
`clearAnimation` duplicates the
`setAnimation(null)` pin already set;
`CookieManager` cookie removal and
`WebStorage.deleteAllData` would
break first-party media-page sessions;
`WebView.pauseTimers` is app-global
and would stall every WebView, not
just this one; font families/sizes and
`blockNetworkLoads` stay a later
survey's / Joe's call.

## The fix

`lockDownDispatchWindowFocusChanged(webView)`
in `AndroidMediaDecoderSource.kt` calls
`webView.dispatchWindowFocusChanged(false)`.
It runs on the standing WebView path
(before JavaScript is enabled, after
`lockDownOnWindowFocusChanged`) and
the throwaway new-window transport
path, like the steps 591-826 lockdowns
(idempotent).

Shell-owned only; no trunk change, so no
SEAM entry is owed.

## Verification

Harness section 881, 8 checks, 9346
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 880 adjacency moved to the
step-827 call that now follows the
window-focus pin. Whole `verify.sh`
run: section 881 PASS (all 8),
harness PASS (no FAIL), Android
compile passed. Native 127 (NDK gone).
