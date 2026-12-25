# M6 step 811 — media WebViews bring to front

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `bd3fc70c867e66d95ddbeed70dc7505425ada4ab`
(local `9927bd2c51c78e754b5abe3be3f2da370cc7c57c`,
tree `a85af143c5ce13fd0727a97414c373ead77dab1a`
verified local = remote).

## The gap

Bring to front was unset anywhere in
the media source (0 hits for
`bringToFront` in app/src, tools, and
docs), so nothing refused a preset
z-order state the wearer never chose.
A fresh WebView has no parent and no
sibling order and no state is ever
restored here (no `restoreState` call),
so bringing it to front before any page
loads cannot change behaviour; the
request apply insets pin (step 810)
only requests insets application and
did not cover z-order.
`View.bringToFront` confirmed in the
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

`lockDownBringToFront(webView)` in
`AndroidMediaDecoderSource.kt` calls
`webView.bringToFront()`. It runs on
the standing WebView path (before
JavaScript is enabled, after
`lockDownRequestApplyInsets`) and the
throwaway new-window transport path,
like the steps 591-810 lockdowns
(idempotent).

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Verification

Harness section 865, 8 checks, 9218
total; `verify.sh` list updated (the
harness file joins the compile
line). Section 864 adjacency moved
to the step-811 call that now
follows the request apply insets pin.
Verify whole `verify.sh` — section 865
PASS (all 8), harness PASS (no
FAIL), Android compile passed,
native 127 (NDK gone).
