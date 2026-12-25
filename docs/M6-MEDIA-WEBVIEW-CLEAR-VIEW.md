# M6 step 792 — media WebViews clear current view content

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `7c9db16bab76ef75be9852bfa05518adb1ff33df`
(local `a7752808bbd181047f307953e263ffe5bce6f091`,
tree `3c45f9dcbdde6e0f08c6847451563fecc7bf30ef`
verified local = remote).

## The gap

Current-view clearing was unset
anywhere in the media source (0 exact
hits for `clearView()` in app/src,
tools and docs; the only `clearView`
substring was
`clearViewTranslationCallback`), so
nothing refused preset rendered
content the wearer never chose. A
fresh WebView has drawn nothing and
no state is ever restored here (no
`restoreState` call), so clearing
before any page loads cannot change
behaviour; the history pin (step 791)
did not cover rendered content.
`WebView.clearView` confirmed in the
android-34 android.jar via javap
(public instance method).

Content drawn by later page loads
stands, so media pages render as
before.

Surveyed and rejected this step:
`pauseTimers` / `resumeTimers` are
app-global across every WebView, not
a per-face pin; `freeMemory` is a
memory-pressure hint, not preset
state; `clearFormData` on the WebView
itself duplicates the stored-database
clear (step 786);
`CookieManager.removeSessionCookies`
/ `removeAllCookies` and
`WebStorage.deleteAllData` would break
first-party media-page sessions (as in
step 790); `clearMatches` (find-in-page
highlights) still has no find UI here.

## The fix

`lockDownClearView(webView)` in
`AndroidMediaDecoderSource.kt` calls
`webView.clearView()`. It runs on
the standing WebView path (before
JavaScript is enabled, after
`lockDownHistory`) and the
throwaway new-window transport path,
like the steps 591-791 lockdowns
(idempotent).

Shell-owned only; no trunk change, so
no SEAM entry is owed.

## Safe, left

- The page's own content once loaded:
  left standing deliberately (media
  pages keep working as before).
- First-party cookie / DOM-storage
  persistence across faces: a later
  survey's call (clearing would break
  media-page sessions).
- Font families and sizes: could change
  how authored pages lay out; a later
  survey's / Joe's call, not a chrome
  pin.
- Service-worker registration itself /
  worker network loads
  (`blockNetworkLoads`): refusing them
  could break pages whose loads are
  mediated by their worker; a later
  survey's / Joe's call.

## Verification

Harness section 846, 8 checks, 9066
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 845 adjacency moved to the
step-792 call that now follows the
history pin.
Verify whole `verify.sh` — section 846
PASS (all 8), harness PASS (no FAIL),
Android compile passed, native 127
(NDK gone).
