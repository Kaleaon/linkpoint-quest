# M6 step 790 — media WebViews clear stored cache

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `7d36d67f957ce5ac5019f41fe8101232416b1bd3`
(local `32dfb6aa6d989b9e8a8c400835784cd18516788f`,
tree `9a589d405b7f966c6d4fd5236ee8924930e5079b`
verified local = remote).

## The gap

Stored WebView cache was unset
anywhere in the media source (0 hits
for `clearCache` in app/src, tools and
docs), so nothing refused preset
stored cached responses the wearer
never chose to keep. Page and
service-worker cache modes are already
pinned `LOAD_NO_CACHE`, so no new
cached responses should be relied on
by this source; the SSL preferences
pin (step 789) did not cover cache
already stored. `WebView.clearCache`
confirmed in the android-34 android.jar
via javap (public instance method,
boolean disk-files argument).

Clearing stored cache cannot change
behaviour for a wearer with nothing
stored, and pages load from the
network either way under
`LOAD_NO_CACHE`; this pin only
refuses preset stored responses.
Stored values are never read.

Surveyed and rejected this step:
`CookieManager.removeSessionCookies`
/ `removeAllCookies` and
`WebStorage.deleteAllData` (0 hits
each) would break first-party
media-page sessions; form data is
already cleared via
`WebViewDatabase.clearFormData`
(step 786); `ServiceWorkerController`
(step 608) and
`setWebContentsDebuggingEnabled`
(step 609) are already pinned.

## The fix

`lockDownStoredCache(webView)` in
`AndroidMediaDecoderSource.kt` calls
`webView.clearCache(true)`, disk
files included. It runs on the
standing WebView path (before
JavaScript is enabled, after
`lockDownSslPreferences`) and the
throwaway new-window transport path,
like the steps 591-789 lockdowns
(idempotent, like the cookie pins of
steps 780-781, the whitelist pin of
step 784, the tracing pin of step 785,
the database pin of step 786, the
client-cert pin of step 787, the
geolocation pin of step 788 and the
SSL preferences pin of step 789).
Cookies and DOM storage are
untouched, so media sessions stand.

Shell-owned only; no trunk change, so
no SEAM entry is owed.

## Safe, left

- The page's own content: left standing
  deliberately (media pages keep loading
  as before).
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

Harness section 844, 8 checks, 9050
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 843 adjacency moved to the
step-790 call that now follows the
SSL preferences pin.
Verify whole `verify.sh` — section 844
PASS (all 8), harness PASS (no FAIL),
Android compile passed, native 127
(NDK gone).
