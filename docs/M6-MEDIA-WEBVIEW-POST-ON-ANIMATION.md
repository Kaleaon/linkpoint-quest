# M6 step 813 — media WebViews post on animation

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `641d502d2d5023c777715c470f5eec379d5e8cdc`
(local `994f1a9392b5aa02ced1a2596710e6b3818181a8`,
tree `31b76fc532bf532841734f0dc42f5acc920ed395`
verified local = remote).

## The gap

Post on animation was unset anywhere
in the media source (0 hits for
`postOnAnimation` in app/src, tools,
and docs), so nothing refused a
preset animation-frame callback-queue
state the wearer never chose. A fresh
WebView has no callbacks queued and
no state is ever restored here (no
`restoreState` call), so posting an
empty callback before any page loads
cannot change behaviour; the post
invalidate on animation pin (step
812) only covers redraw, not the
callback queue.
`View.postOnAnimation` confirmed in
the android-34 android.jar via javap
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

`lockDownPostOnAnimation(webView)`
in `AndroidMediaDecoderSource.kt`
calls `webView.postOnAnimation { }`.
It runs on the standing WebView path
(before JavaScript is enabled, after
`lockDownPostInvalidateOnAnimation`)
and the throwaway new-window
transport path, like the steps
591-812 lockdowns (idempotent).

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Verification

Harness section 867, 8 checks, 9234
total; `verify.sh` list updated (the
harness file joins the compile
line). Section 866 adjacency moved
to the step-813 call that now
follows the post invalidate on
animation pin.
Verify whole `verify.sh` — section 867
PASS (all 8), harness PASS (no
FAIL), Android compile passed,
native 127 (NDK gone).
