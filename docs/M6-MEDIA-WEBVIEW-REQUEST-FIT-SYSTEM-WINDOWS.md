# M6 step 820 — media WebViews request fit system windows

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `92e7bc2a9f8eb0d4261e10196054937937c762c5`
(local `198db7181f07cdc828da3e1ffee540e050cde957`,
tree `930f06fa55b21617ea49c909a595c6c9c3be04af`
verified local = remote).

## The gap

Request fit system windows was unset
anywhere in the media source (0 hits for
`requestFitSystemWindows` in app/src,
tools, and docs), so nothing refused a
preset pending system-window fit the
wearer never chose. A fresh WebView has
no parent window to fit, system-window
fitting is already pinned false, and no
state is ever restored here (no
`restoreState` call), so requesting it
before any page loads cannot change
behaviour; the dispatch window system
UI visibility pin (step 819) only covers
window flags, not a pending fit.
`View.requestFitSystemWindows` confirmed
in the android-34 android.jar via javap
(public instance method on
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

`lockDownRequestFitSystemWindows(webView)`
in `AndroidMediaDecoderSource.kt` calls
`webView.requestFitSystemWindows()`. It
runs on the standing WebView path (before
JavaScript is enabled, after
`lockDownDispatchWindowSystemUiVisibility`)
and the throwaway new-window transport
path, like the steps 591-819 lockdowns
(idempotent).

Shell-owned only; no trunk change, so no
SEAM entry is owed.

## Verification

Harness section 874, 8 checks, 9290
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 873 adjacency moved to the
step-820 call that now follows the
dispatch window system UI visibility
pin. Verify whole `verify.sh` — section
874 PASS (all 8); first run one
window-insets count failure from a
comment naming the pinned property
(fixed by rewording), second run one
unrelated connect failure (GetMesh
fallback), rerun harness PASS (no FAIL),
Android compile passed, native 127 (NDK
gone).
