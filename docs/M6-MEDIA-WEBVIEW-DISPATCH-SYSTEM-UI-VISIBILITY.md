# M6 step 818 — media WebViews dispatch system UI visibility

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `13d25be015ed094aa381ce2922563731f6402300`
(local `96a4a7ffabd1794da8d41d9358310ebc608f0c46`,
tree `535e53ed1d8e61b84aa85db04a7307a82efcc332`
verified local = remote).

## The gap

Dispatch system UI visibility was unset
anywhere in the media source (0 hits
for `dispatchSystemUiVisibilityChanged`
in app/src, tools, and docs), so
nothing refused preset system UI
flags the wearer never chose.
A fresh WebView's system UI visibility
is zero and no state is ever restored
here (no `restoreState` call), so
dispatching zero before any page loads
cannot change behaviour; the dispatch
window visibility pin (step 817) only
covers window visibility, not system
UI visibility.
`View.dispatchSystemUiVisibilityChanged`
confirmed in the android-34
android.jar via javap (public instance
method on `android.view.View`, taking
the visibility flags; zero is already
the fresh WebView's system UI
visibility in this source).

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

`lockDownDispatchSystemUiVisibility(webView)`
in `AndroidMediaDecoderSource.kt`
calls
`webView.dispatchSystemUiVisibilityChanged(0)`.
It runs on the standing WebView path
(before JavaScript is enabled, after
`lockDownDispatchWindowVisibility`) and
the throwaway new-window transport
path, like the steps 591-817
lockdowns (idempotent).

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Verification

Harness section 872, 8 checks, 9274
total; `verify.sh` list updated (the
harness file joins the compile
line). Section 871 adjacency moved
to the step-818 call that now
follows the dispatch window
visibility pin. Verify whole
`verify.sh` — section 872 PASS (all
8); first run one unrelated connect
failure (GetMesh fallback), rerun
harness PASS (no FAIL), Android
compile passed, native 127 (NDK gone).
