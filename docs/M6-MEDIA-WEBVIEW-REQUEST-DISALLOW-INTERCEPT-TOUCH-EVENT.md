# M6 step 824 — media WebViews request disallow intercept touch event allowed

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `4cda873aa407d87bc6935620f695c02275a229b1`
(local `ab465be056dc04c44d1c19ea6e624336e297a425`,
tree `590ce09cc386ee7d1c144fd6ce44a4b1c9b33bbc`
verified local = remote).

## The gap

Request disallow intercept touch event
was unset anywhere in the media source
(0 hits for
`requestDisallowInterceptTouchEvent` in
app/src, tools, and docs), so nothing
refused a preset disallow-intercept
flag the wearer never chose. A fresh
WebView has no parent and no state is
ever restored here (no `restoreState`
call), so requesting false before any
page loads cannot change behaviour; the
hover pin (step 823) only covers hover,
not touch interception.
`ViewGroup.requestDisallowInterceptTouchEvent`
confirmed in the android-34 android.jar
via javap (public instance method on
`android.view.ViewGroup`).

Surveyed and rejected this step:
`resetPivot` would undo the pivotX /
pivotY pins (steps 697/698, pivot at
0,0) by restoring the centre pivot;
`onRtlPropertiesChanged` would need a
second `LAYOUT_DIRECTION_INHERIT`
occurrence the layout-direction harness
counts exactly once;
`drawableHotspotChanged` duplicates the
dispatch pin (step 822);
`clearAnimation` duplicates the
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

`lockDownRequestDisallowInterceptTouchEvent(webView)`
in `AndroidMediaDecoderSource.kt` calls
`webView.requestDisallowInterceptTouchEvent(false)`.
It runs on the standing WebView path
(before JavaScript is enabled, after
`lockDownOnHoverChanged`) and the
throwaway new-window transport path,
like the steps 591-823 lockdowns
(idempotent).

Shell-owned only; no trunk change, so no
SEAM entry is owed.

## Verification

Harness section 878, 8 checks, 9322
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 877 adjacency moved to the
step-824 call that now follows the
hover pin. Verify whole `verify.sh` —
section 878 PASS (all 8); first run one
unrelated connect failure (GetMesh
fallback), rerun harness PASS (no
FAIL), Android compile passed, native
127 (NDK gone).
