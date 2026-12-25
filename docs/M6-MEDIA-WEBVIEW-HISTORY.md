# M6 step 791 — media WebViews clear back/forward history

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `19699d0c1fb894a5878798b3fbdb872f3fa18d0e`
(local `296a8827cafcb2b3ba9868db9e6ec1c988aa04c2`,
tree `08f98556e7d4365ef4d6f3c0b366fdb2b3af0e2a`
verified local = remote).

## The gap

Back/forward history clearing was unset
anywhere in the media source (0 hits for
`clearHistory` in app/src, tools and
docs), so nothing refused preset history
the wearer never chose. A fresh WebView
starts empty and no state is ever
restored here (no `restoreState` call;
instance-state saving was refused in
step 612), so clearing before any page
loads cannot change behaviour; the
stored cache pin (step 790) did not
cover history. `WebView.clearHistory`
confirmed in the android-34 android.jar
via javap (public instance method).

History built by later navigation
stands, so the media history buttons
(`goBack` / `goForward`) work as before.

Surveyed and rejected this step:
`CookieManager.removeSessionCookies`
/ `removeAllCookies` and
`WebStorage.deleteAllData` would break
first-party media-page sessions (as in
step 790); `clearMatches` (find-in-page
highlights) has no find UI here to
preset, a later survey's call.

## The fix

`lockDownHistory(webView)` in
`AndroidMediaDecoderSource.kt` calls
`webView.clearHistory()`. It runs on
the standing WebView path (before
JavaScript is enabled, after
`lockDownStoredCache`) and the
throwaway new-window transport path,
like the steps 591-790 lockdowns
(idempotent).

Shell-owned only; no trunk change, so
no SEAM entry is owed.

## Safe, left

- The page's own content and its later
  navigation history: left standing
  deliberately (media pages and history
  buttons keep working as before).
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

Harness section 845, 8 checks, 9058
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 844 adjacency moved to the
step-791 call that now follows the
stored cache pin.
Verify whole `verify.sh` — section 845
PASS (all 8), harness PASS (no FAIL),
Android compile passed, native 127
(NDK gone).
