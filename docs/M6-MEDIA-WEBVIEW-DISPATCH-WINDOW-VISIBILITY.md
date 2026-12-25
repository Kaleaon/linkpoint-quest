# M6 step 817 — media WebViews dispatch window visibility

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `d06f5d8e11b05ab17dc31fc511f6f777c6f0f923`
(local `5a9776139e4b859088f600d017a2736216ede14d`,
tree `81104709ae7b8caa3003ecec06f5c9a194938b31`
verified local = remote).

## The gap

Dispatch window visibility was unset
anywhere in the media source (0 hits
for `dispatchWindowVisibilityChanged`
in app/src, tools, and docs), so
nothing refused a preset hidden
window state the wearer never chose.
A fresh WebView's window is visible
and no state is ever restored here
(no `restoreState` call), so
dispatching `View.VISIBLE` before any
page loads cannot change behaviour;
the dispatch display hint pin (step
816) only covers the display hint,
not window visibility.
`View.dispatchWindowVisibilityChanged`
confirmed in the android-34
android.jar via javap (public instance
method on `android.view.View`, taking
the visibility; `View.VISIBLE` is
already the pinned visibility,
transition visibility, and display
hint in this source).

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

`lockDownDispatchWindowVisibility(webView)`
in `AndroidMediaDecoderSource.kt`
calls
`webView.dispatchWindowVisibilityChanged(View.VISIBLE)`.
It runs on the standing WebView path
(before JavaScript is enabled, after
`lockDownDispatchDisplayHint`) and
the throwaway new-window transport
path, like the steps 591-816
lockdowns (idempotent).

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Verification

Harness section 871, 8 checks, 9266
total; `verify.sh` list updated (the
harness file joins the compile
line). Section 870 adjacency moved
to the step-817 call that now
follows the dispatch display hint
pin. Verify whole `verify.sh` —
section 871 PASS (all 8), harness
PASS (no FAIL), Android compile
passed, native 127 (NDK gone).
