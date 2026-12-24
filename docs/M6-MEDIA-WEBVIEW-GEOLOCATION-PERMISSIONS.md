# M6 step 788 — media WebViews clear stored geolocation permissions

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `e65af21fbf930da1e9495ab1e46377c6c296b9cd`
(local `fa5ed8fb0d6680fa30e3c3e278008810f391204c`,
tree `b02f02a7dc828cf329eeee53e5bf447e5a70ca93`
verified local = remote).

## The gap

Stored geolocation permissions were
unset anywhere in the media source
(0 hits for
`GeolocationPermissions.getInstance` /
`clearAll` in app/src, tools and docs),
so nothing refused preset stored
allowed origins the wearer never chose
to keep. Geolocation is already pinned
off (`setGeolocationEnabled(false)`,
step 594) and the prompt callback
refuses without retaining
(`callback?.invoke(origin, false, false)`),
so no new permissions should be stored
by this source; the client-cert
preferences pin (step 787) did not
cover permissions already stored.
`GeolocationPermissions.clearAll`
confirmed in the android-34 android.jar
via javap (public, on the
`GeolocationPermissions` singleton from
`getInstance()`).

Clearing stored permissions cannot
change behaviour for a wearer who never
stored any, and location stays refused
either way; this pin only refuses
preset stored allowed origins. Stored
values are never read.

## The fix

`lockDownGeolocationPermissions` in
`AndroidMediaDecoderSource.kt` calls
`GeolocationPermissions.getInstance().clearAll()`.
It runs on the standing WebView path
(before JavaScript is enabled, after
`lockDownClientCertPreferences`) and the
throwaway new-window transport path,
like the steps 591-787 lockdowns
(app-global, idempotent, like the
cookie pins of steps 780-781, the
whitelist pin of step 784, the tracing
pin of step 785, the database pin of
step 786 and the client-cert pin of
step 787).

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

Harness section 842, 8 checks, 9034
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 841 adjacency moved to the
step-788 call that now follows the
client-cert pin.
Verify whole `verify.sh` — section 842
PASS (all 8), harness PASS (no FAIL),
Android compile passed, native 127
(NDK gone).
