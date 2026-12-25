# M6 step 804 — media WebViews remove all child views

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `868b6d69f4e6f3c779ed7f9df5eee61f159689fa`
(local `36fcb5235f827c145fe610872ab8629c2dd6563b`,
tree `676b65a09f0122c412dbde189339ff2dde1c2caf`
verified local = remote).

## The gap

Child-view removal was unset
anywhere in the media source (0 hits
for `removeAllViews` in app/src and
tools; docs mentioned it only as a
surveyed alternative), so nothing
refused a preset child view the
wearer never chose. A fresh WebView
has no child views and no state is
ever restored here (no
`restoreState` call), so removing
before any page loads cannot change
behaviour; the stop nested scroll
pin (step 803) did not cover it.
`ViewGroup.removeAllViews` confirmed
in the android-34 android.jar via
javap (public instance method on
`android.view.ViewGroup`, inherited
by WebView).

Surveyed and rejected this step:
`clearChildFocus` takes the child
view as an argument, so there is no
preset child to name;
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

`lockDownRemoveAllViews(webView)`
in `AndroidMediaDecoderSource.kt`
calls `webView.removeAllViews()`.
It runs on the standing WebView
path (before JavaScript is enabled,
after `lockDownStopNestedScroll`)
and the throwaway new-window
transport path, like the steps
591-803 lockdowns (idempotent).

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Verification

Harness section 858, 8 checks, 9162
total; `verify.sh` list updated (the
harness file joins the compile
line). Section 857 adjacency moved
to the step-804 call that now
follows the stop nested scroll pin.
Verify whole `verify.sh` — section
858 PASS (all 8); first run had one
unrelated event-queue timing
failure, rerun harness PASS (no
FAIL), Android compile passed,
native 127 (NDK gone).
