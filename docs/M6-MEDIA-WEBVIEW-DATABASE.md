# M6 step 786 — media WebViews clear stored database entries

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `ffd48731df2b0d7a82a61295b259685948e71678`
(local `42fb0943001f122cbb942ee387316c5d5ca6c98e`,
tree `bce88291a181f64af3ba5f2e61f5f81ab35f3ebd`
verified local = remote).

## The gap

Stored WebView database entries were
unset anywhere in the media source
(0 hits for `WebViewDatabase`,
`clearFormData`, `clearUsernamePassword`
and `clearHttpAuthUsernamePassword` in
app/src, tools and docs), so nothing
refused preset stored form data or
credentials the wearer never chose to
keep. Form-data and password saving
are already pinned off
(`saveFormData = false`,
`savePassword = false`) and HTTP auth
is refused, so no new entries should
be written by this source; the tracing
pin (step 785) did not cover entries
already stored. `WebViewDatabase`
confirmed in the android-34 android.jar
via javap (public static
`getInstance(Context)`, abstract
`hasFormData` / `clearFormData`,
`hasUsernamePassword` /
`clearUsernamePassword`,
`hasHttpAuthUsernamePassword` /
`clearHttpAuthUsernamePassword`).

Clearing only entries that are present
cannot change behaviour for a wearer
who never stored any; this pin only
refuses preset stored form data /
credentials. Stored values are never
read.

## The fix

`lockDownWebViewDatabase` in
`AndroidMediaDecoderSource.kt` clears
stored form data, username/password
and HTTP-auth credentials if (and only
if) present. It runs on the standing
WebView path (before JavaScript is
enabled, after `lockDownTracing`) and
the throwaway new-window transport
path, like the steps 591-785 lockdowns
(app-global, idempotent, like the
cookie pins of steps 780-781, the
whitelist pin of step 784 and the
tracing pin of step 785).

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

Harness section 840, 8 checks, 9018
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 839 adjacency moved to the
step-786 call that now follows the
tracing pin.
Verify whole `verify.sh` — first run
section 840 failed one count in the
new check itself (plus an unrelated
connect timing failure); fixed, rerun
section 840 PASS (all 8), harness
PASS (no FAIL), Android compile
passed, native 127 (NDK gone).
