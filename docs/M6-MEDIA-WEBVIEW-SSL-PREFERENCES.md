# M6 step 789 — media WebViews clear stored SSL preferences

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `0ac785462e35e1a9c60f99466b68fdf643eb49e6`
(local `cea7fff330c133c124de632fce72d02b1cbaa9c2`,
tree `70313ed843f9ee14a75aacf8054f396c57367d96`
verified local = remote).

## The gap

Stored SSL preferences were unset
anywhere in the media source (0 hits
for `clearSslPreferences` /
`SslPreferences` in app/src, tools and
docs), so nothing refused preset
stored decisions to proceed past
certificate errors the wearer never
chose to keep. SSL errors are already
cancelled, never proceeded past
(`handler?.cancel()` in both
`onReceivedSslError` overrides,
step 430; `handler?.proceed` appears
nowhere), so no new preferences should
be stored by this source; the
geolocation permissions pin (step 788)
did not cover preferences already
stored. `WebView.clearSslPreferences`
confirmed in the android-34 android.jar
via javap (public instance method).

Clearing stored preferences cannot
change behaviour for a wearer who never
stored any, and bad certificates stay
refused either way; this pin only
refuses preset stored proceed
decisions. Stored values are never
read.

## The fix

`lockDownSslPreferences(webView)` in
`AndroidMediaDecoderSource.kt` calls
`webView.clearSslPreferences()`.
It runs on the standing WebView path
(before JavaScript is enabled, after
`lockDownGeolocationPermissions`) and
the throwaway new-window transport
path, like the steps 591-788 lockdowns
(idempotent, like the cookie pins of
steps 780-781, the whitelist pin of
step 784, the tracing pin of step 785,
the database pin of step 786, the
client-cert pin of step 787 and the
geolocation pin of step 788).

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

Harness section 843, 8 checks, 9042
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 842 adjacency moved to the
step-789 call that now follows the
geolocation pin.
Verify whole `verify.sh` — section 843
PASS (all 8), harness PASS (no FAIL),
Android compile passed, native 127
(NDK gone).
