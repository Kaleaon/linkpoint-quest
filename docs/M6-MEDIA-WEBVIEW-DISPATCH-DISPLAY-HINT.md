# M6 step 816 — media WebViews dispatch display hint

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `c8f950d4ab6d994cd689e6219b8ec07baa3c25e2`
(local `ce998786b90dbcaf4692ad057cb094f8ead81b41`,
tree `e4e91380c9b34f5ba03a72cfb748a7a564ff57a6`
verified local = remote).

## The gap

Dispatch display hint was unset
anywhere in the media source (0 hits
for `dispatchDisplayHint` in app/src,
tools, and docs), so nothing refused a
preset hidden-hint state the wearer
never chose. A fresh WebView is
visible and no state is ever restored
here (no `restoreState` call), so
dispatching `View.VISIBLE` before any
page loads cannot change behaviour;
the compute scroll pin (step 815)
only covers scroll computation, not
the display hint.
`View.dispatchDisplayHint` confirmed
in the android-34 android.jar via
javap (public instance method on
`android.view.View`, taking the
visibility hint; `View.VISIBLE` is
already the pinned visibility and
transition visibility in this source).

Surveyed and rejected this step:
`scrollTo(0, 0)` duplicates the
`scrollX = 0` / `scrollY = 0` pins
already set; `buildDrawingCache`
contradicts the drawing-cache-enabled
pin (off) and the destroy drawing
cache pin (step 800);
`onStartTemporaryDetach` /
`onFinishTemporaryDetach` simulate a
detach the view never undergoes;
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

`lockDownDispatchDisplayHint(webView)`
in `AndroidMediaDecoderSource.kt`
calls
`webView.dispatchDisplayHint(View.VISIBLE)`.
It runs on the standing WebView path
(before JavaScript is enabled, after
`lockDownComputeScroll`) and the
throwaway new-window transport path,
like the steps 591-815 lockdowns
(idempotent).

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Verification

Harness section 870, 8 checks, 9258
total; `verify.sh` list updated (the
harness file joins the compile
line). Section 869 adjacency moved
to the step-816 call that now
follows the compute scroll pin.
Verify whole `verify.sh` —
section 870 PASS (all 8); first run
one unrelated connect failure (kick
mid-handshake), rerun harness PASS
(no FAIL), Android compile passed,
native 127 (NDK gone).
