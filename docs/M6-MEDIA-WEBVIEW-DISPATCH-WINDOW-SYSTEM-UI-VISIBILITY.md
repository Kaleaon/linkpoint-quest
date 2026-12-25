# M6 step 819 — media WebViews dispatch window system UI visibility

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `e9f61dc5287e6158fb6b6e23dcf7e4f9f7ac98d8`
(local `1c3e57f2e7bbb6bc78cbd78b257c8dfbdd0d8b89`,
tree `1fb0d9de1434f90e33f2fdbaca302b905e1fef7f`
verified local = remote).

## The gap

Dispatch window system UI visibility
was unset anywhere in the media source
(0 hits for
`dispatchWindowSystemUiVisiblityChanged`
in app/src, tools, and docs), so
nothing refused preset window system
UI flags the wearer never chose.
A fresh WebView's window system UI
visibility is zero and no state is
ever restored here (no `restoreState`
call), so dispatching zero before any
page loads cannot change behaviour;
the dispatch system UI visibility pin
(step 818) only covers the view's own
flags, not the window's.
`View.dispatchWindowSystemUiVisiblityChanged`
confirmed in the android-34
android.jar via javap (public instance
method on `android.view.View`, taking
the visibility flags; the platform
spelling really is Visiblity).

Surveyed and rejected this step:
`dispatchVisibilityChanged` is
protected on `View`, not callable
here; `dispatchWindowFocusChanged`
would claim a focus state the
offscreen media WebView does not
hold; `dispatchConfigurationChanged`
needs a `Configuration` this source
does not own; `clearAnimation`
duplicates the `setAnimation(null)`
pin already set; `CookieManager`
cookie removal and
`WebStorage.deleteAllData` would
break first-party media-page
sessions (as in step 790);
`WebView.pauseTimers` is app-global
and would stall every WebView, not
just this one; font families/sizes
and `blockNetworkLoads` stay a later
survey's / Joe's call.

## The fix

`lockDownDispatchWindowSystemUiVisibility(webView)`
in `AndroidMediaDecoderSource.kt`
calls
`webView.dispatchWindowSystemUiVisiblityChanged(0)`.
It runs on the standing WebView path
(before JavaScript is enabled, after
`lockDownDispatchSystemUiVisibility`)
and the throwaway new-window
transport path, like the steps
591-818 lockdowns (idempotent).

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Verification

Harness section 873, 8 checks, 9282
total; `verify.sh` list updated (the
harness file joins the compile
line). Section 872 adjacency moved
to the step-819 call that now
follows the dispatch system UI
visibility pin. Verify whole
`verify.sh` — section 873 PASS (all
8), harness PASS (no FAIL), Android
compile passed, native 127 (NDK gone).
