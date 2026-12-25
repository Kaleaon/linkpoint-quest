# M6 step 832 — media WebViews check laid out

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `1363fa40b857a548476816ec3a20c3122a873c56`
(local `b60519739cb2910bc254ffa182b64f4c49f5dcb3`,
tree `7824d3a45923967583ace4ff897cda24079acf26`
verified local = remote).

## The gap

The laid-out-state check was unset
anywhere in the media source (0 hits
in app/src, tools, docs), so nothing
asked the fresh view whether it is
laid out before a page could claim
laid-out state. A fresh offscreen
WebView has never been laid out, and
no state is ever restored here (no
`restoreState` call), so running the
check before any page loads and
discarding the result lays out
nothing and cannot change behaviour;
the attachment pin (step 831) covers
attachment only. `View.isLaidOut`
confirmed in the android-34
android.jar via javap (public
instance method returning boolean on
`android.view.View`).

Surveyed and rejected this step:
`cancelLongPress`, `cancelDragAndDrop`,
`releasePointerCapture` and
`clearFocus` are already pinned by
earlier lockdowns; `clearAnimation`
duplicates the `setAnimation(null)`
pin already set; `CookieManager`
cookie removal and
`WebStorage.deleteAllData` would
break first-party media-page
sessions; `WebView.pauseTimers` is
app-global and would stall every
WebView, not just this one; font
families/sizes and
`blockNetworkLoads` stay a later
survey's / Joe's call.

## The fix

`lockDownIsLaidOut(webView)`
in `AndroidMediaDecoderSource.kt`
calls
`webView.isLaidOut()`.
It runs on the standing WebView path
(before JavaScript is enabled, after
`lockDownIsAttachedToWindow`)
and the throwaway new-window
transport path, like the steps
591-831 lockdowns (idempotent).

Shell-owned only; no trunk change, so
no SEAM entry is owed.

## Verification

Harness section 886, 8 checks, 9386
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 885 adjacency moved to the
step-832 call that now follows the
attachment pin. Whole `verify.sh`
run: section 886 PASS (all 8); first
run one unrelated connect-timing
failure (texture fetcher over
GetTexture), rerun harness PASS (no
FAIL), Android compile passed, native
127 (NDK gone, as expected on this VM
until the toolchain is
restored here).
