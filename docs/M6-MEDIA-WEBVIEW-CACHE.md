# M6 step 595 — media WebViews refuse the HTTP cache

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `3145406c703cf12fbb4cee0593a145dc658980ca`
(local `7a9b135569be6bc6f7f0906c88d8c01668d961f0`,
tree `274fef0f48185dd0e3ceb3cc054c695366c9d32d`
verified local = remote).

## The gap

Step 594 left the cache mode / app
cache switches as a later survey's
call. The app-cache switch is gone
from the platform stub (compileSdk 37
`WebSettings` has no app-cache API),
so `cacheMode` is the switch that
governs this — and it rode its
`LOAD_DEFAULT`, honouring HTTP cache
headers, so an object-owner page's
resources could persist in the WebView
HTTP cache on the headset across faces
and logins, where a later page could
probe what was loaded before through
cache timing or stored responses.

## The fix

`lockDownCache` in
`AndroidMediaDecoderSource.kt` pins
`cacheMode = WebSettings.LOAD_NO_CACHE`
on every media WebView this source
creates: the standing page (before
JavaScript is enabled) and the
throwaway new-window transport. Pages
load from the network as before; only
reuse of stored responses is off, at
the cost of refetching on a reload.
Script, DOM storage and first-party
cookies unchanged.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Trunk `Caps.fetch` reply parse:
  vendored, a SEAM divergence if taken;
  the step-588 shell filter is the check.
- First-party cookie / DOM-storage
  persistence across faces: a later
  survey's call (clearing would break
  media-page sessions).

## Verification

Harness section 649, 8 checks, 7490
total; `verify.sh` list updated (the
harness file joins the compile line).
Whole `verify.sh`: harness PASS,
Android compile passed, native 127
(NDK gone).
