# M6 step 798 — media WebViews clear disappearing children

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `c78536683a210905d9c9e87501c369d5faf561e9`
(local `7d121d00ec869e4c745e51a382131fde3a187218`,
tree `df041215de91767942e5ea7d3c07f7b59f9f8ea6`
verified local = remote).

## The gap

Disappearing-children clearing was
unset anywhere in the media source
(0 hits for `clearDisappearingChildren`
in app/src and tools; docs mentions
only as a surveyed alternative in
earlier steps), so nothing refused
preset disappearing children the
wearer never chose. A fresh WebView
has no disappearing children and no
state is ever restored here (no
`restoreState` call), so clearing
before any page loads cannot change
behaviour; the cancel pending input
events pin (step 797) did not cover
disappearing children.
`ViewGroup.clearDisappearingChildren`
confirmed in the android-34
android.jar via javap (public
instance method on
`android.view.ViewGroup`, inherited
by `WebView` via `AbsoluteLayout`).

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

`lockDownClearDisappearingChildren(webView)`
in `AndroidMediaDecoderSource.kt`
calls `webView.clearDisappearingChildren()`.
It runs on the standing WebView
path (before JavaScript is enabled,
after `lockDownCancelPendingInputEvents`)
and the throwaway new-window
transport path, like the steps
591-797 lockdowns (idempotent).

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Verification

Harness section 852, 8 checks, 9114
total; `verify.sh` list updated (the
harness file joins the compile
line). Section 851 adjacency moved
to the step-798 call that now
follows the cancel pending input
events pin.
Verify whole `verify.sh` — section
852 PASS (all 8), harness PASS (no
FAIL), Android compile passed,
native 127 (NDK gone).
