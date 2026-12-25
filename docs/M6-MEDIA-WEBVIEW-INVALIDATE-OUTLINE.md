# M6 step 801 — media WebViews invalidate outline

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `7fe16e4e924dbeba94c7e7391a46160227c4a2a5`
(local `6f862de0e808ff07d3b123e29748ea896327b87e`,
tree `0a36d168f98f9046a6cba3f1e79fc6f6e1bb89e9`
verified local = remote).

## The gap

Outline invalidation was unset
anywhere in the media source
(0 hits for `invalidateOutline`
in app/src, tools and docs), so
nothing refused a preset outline
the wearer never chose. A fresh
WebView has no built outline and
no state is ever restored here
(no `restoreState` call), so
invalidating before any page loads
cannot change behaviour; the
outline provider is already pinned
to the background provider and the
destroy drawing cache pin (step 800)
did not cover a preset outline.
`View.invalidateOutline` confirmed
in the android-34 android.jar via
javap (public instance method on
`android.view.View`).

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

`lockDownInvalidateOutline(webView)`
in `AndroidMediaDecoderSource.kt`
calls `webView.invalidateOutline()`.
It runs on the standing WebView
path (before JavaScript is enabled,
after `lockDownDestroyDrawingCache`)
and the throwaway new-window
transport path, like the steps
591-800 lockdowns (idempotent).

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Verification

Harness section 855, 8 checks, 9138
total; `verify.sh` list updated (the
harness file joins the compile
line). Section 854 adjacency moved
to the step-801 call that now
follows the destroy drawing cache
pin.
Verify whole `verify.sh` — section 855
PASS (all 8), harness PASS (no FAIL),
Android compile passed, native 127
(NDK gone).
