# M6 step 802 — media WebViews jump drawables

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `e57dbfa8971c6d61d33a51f74183f7b7746df225`
(local `44c99598185dd52584e0340593ec7345f363e937`,
tree `259709712495644eac14a28faf6a752c1699a1e2`
verified local = remote).

## The gap

Drawable jump-to-current-state was
unset anywhere in the media source
(0 hits for `jumpDrawablesToCurrentState`
in app/src, tools and docs), so
nothing refused a preset drawable
animation the wearer never chose. A
fresh WebView has no animating
drawables and no state is ever
restored here (no `restoreState`
call), so jumping before any page
loads cannot change behaviour; the
invalidate outline pin (step 801)
did not cover it.
`View.jumpDrawablesToCurrentState`
confirmed in the android-34
android.jar via javap (public
instance method on `android.view.View`).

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

`lockDownJumpDrawables(webView)`
in `AndroidMediaDecoderSource.kt`
calls
`webView.jumpDrawablesToCurrentState()`.
It runs on the standing WebView
path (before JavaScript is enabled,
after `lockDownInvalidateOutline`)
and the throwaway new-window
transport path, like the steps
591-801 lockdowns (idempotent).

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Verification

Harness section 856, 8 checks, 9146
total; `verify.sh` list updated (the
harness file joins the compile
line). Section 855 adjacency moved
to the step-802 call that now
follows the invalidate outline pin.
Verify whole `verify.sh` — section 856
PASS (all 8), harness PASS (no FAIL),
Android compile passed, native 127
(NDK gone).
