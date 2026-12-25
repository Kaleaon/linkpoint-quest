# M6 step 822 — media WebViews dispatch drawable hotspot changed at origin

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `82abe82fb04a4d4a56184757ca88334fcfe039be`
(local `996c7482a558f4e9a799c724d50d8e22fb13e2d8`,
tree `dad7dd075a32a11ac9f5dbcaee77ffb69c3c72b2`
verified local = remote).

## The gap

Dispatch drawable hotspot changed was
unset anywhere in the media source (0
hits for `dispatchDrawableHotspotChanged`
in app/src, tools, and docs), so nothing
refused a preset drawable hotspot the
wearer never chose. A fresh WebView has
no drawable hotspot and no state is ever
restored here (no `restoreState` call),
so dispatching the origin before any
page loads cannot change behaviour; the
pointer capture pin (step 821) only
covers captured-pointer state, not the
drawable hotspot.
`View.dispatchDrawableHotspotChanged`
confirmed in the android-34 android.jar
via javap (public instance method on
`android.view.View`).

Surveyed and rejected this step:
`dispatchVisibilityChanged` is protected
on `View`, not callable here;
`dispatchWindowFocusChanged` would claim
a focus state the offscreen media
WebView does not hold;
`dispatchConfigurationChanged` needs a
`Configuration` this source does not
own; `clearAnimation` duplicates the
`setAnimation(null)` pin already set;
`CookieManager` cookie removal and
`WebStorage.deleteAllData` would break
first-party media-page sessions (as in
step 790); `WebView.pauseTimers` is
app-global and would stall every
WebView, not just this one; font
families/sizes and `blockNetworkLoads`
stay a later survey's / Joe's call.

## The fix

`lockDownDispatchDrawableHotspotChanged(webView)`
in `AndroidMediaDecoderSource.kt` calls
`webView.dispatchDrawableHotspotChanged(0f, 0f)`.
It runs on the standing WebView path
(before JavaScript is enabled, after
`lockDownDispatchPointerCaptureChanged`) and
the throwaway new-window transport
path, like the steps 591-821 lockdowns
(idempotent).

Shell-owned only; no trunk change, so no
SEAM entry is owed.

## Verification

Harness section 876, 8 checks, 9306
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 875 adjacency moved to the
step-822 call that now follows the
pointer capture pin. Verify whole
`verify.sh` — section 876 PASS (all
8), harness PASS (no FAIL), Android
compile passed, native 127 (NDK gone).
