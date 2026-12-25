# M6 step 825 — media WebViews report aggregated visibility visible

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `4a30a8d71e9ed8eb2aef0d21b2c594bb8b41c642`
(local `cacc2cebda4ff81facf221008543d7db9d39dfcf`,
tree `d68e627d93b5d8b664d58ce8a161975ed7318f22`
verified local = remote).

## The gap

Aggregated visibility was unset
anywhere in the media source (0 hits
for `onVisibilityAggregated` in
app/src, tools, and docs), so nothing
refused a preset aggregated-invisible
state the wearer never chose. A fresh
WebView is visible and no state is
ever restored here (no `restoreState`
call), so reporting true before any
page loads cannot change behaviour;
the disallow-intercept pin (step 824)
only covers touch interception, not
aggregated visibility.
`View.onVisibilityAggregated`
confirmed in the android-34 android.jar
via javap (public instance method on
`android.view.View`;
`dispatchVisibilityAggregated` is not
in the public jar and
`drawableStateChanged` is protected).

Surveyed and rejected this step:
`drawableStateChanged` is protected;
`clearAnimation` duplicates the
`setAnimation(null)` pin already set;
`CookieManager` cookie removal and
`WebStorage.deleteAllData` would break
first-party media-page sessions;
`WebView.pauseTimers` is app-global
and would stall every WebView, not
just this one; font families/sizes and
`blockNetworkLoads` stay a later
survey's / Joe's call.

## The fix

`lockDownOnVisibilityAggregated(webView)`
in `AndroidMediaDecoderSource.kt` calls
`webView.onVisibilityAggregated(true)`.
It runs on the standing WebView path
(before JavaScript is enabled, after
`lockDownRequestDisallowInterceptTouchEvent`)
and the throwaway new-window transport
path, like the steps 591-824 lockdowns
(idempotent).

Shell-owned only; no trunk change, so no
SEAM entry is owed.

## Verification

Harness section 879, 8 checks, 9330
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 878 adjacency moved to the
step-825 call that now follows the
disallow-intercept pin. Three whole
`verify.sh` runs: section 879 PASS
(all 8) every run, with one or two
unrelated connect-timing failures each
run (kick mid-handshake, failed
re-enter, GetMesh fallback — a
different one each time, none in this
step's surface), so the script stopped
before its Android stage; the Android
compile stage was then run standalone
from the same script lines and passed.
Native 127 (NDK gone).
