# M6 step 781 — media WebViews pin first-party cookie acceptance to platform default

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `2b112a7c12d4af37b515690f6d355047387253ef`
(local `7a67f412dc837225955038c1cd9b29b59dfcfb26`,
tree `374a482862b2ea23c9d1ce89707333b2fe3866d0`
verified local = remote).

## The gap

First-party cookie acceptance was unset
anywhere in the media source, so nothing
refused a preset disabling of it the
wearer never chose. The file-scheme
cookie pin (step 780) and the third-party
cookie pin (step 592) did not cover it.
Step 592 already relies on the default:
first-party cookies still work, so a
media page's own login/session flow is
unchanged. `setAcceptCookie` confirmed
in the android-34 android.jar via javap;
the only prior hit was section 646's
check asserting it stayed unset.

`true` is the documented platform
default, so pinning it cannot change
behaviour. Third-party cookies stay
refused (592) and file-scheme cookies
stay refused (780); this pin only refuses
a preset disabling of the first-party
cookies the shell already depends on.

## The fix

`lockDownAcceptCookie` in
`AndroidMediaDecoderSource.kt` pins it
to true (the platform default) at
creation. It runs on the standing page
path (before JavaScript is enabled,
after `lockDownFileSchemeCookies`) and
the throwaway new-window transport path,
like the steps 591-780 lockdowns; the
setter is app-global, so the pin is
idempotent like the service-worker
lockdown.

Shell-owned only; no trunk change, so
no SEAM entry is owed.

## Safe, left

- The page's own content: left standing
  deliberately (media pages keep loading
  and keeping their sessions as before).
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

Harness section 835, 8 checks, 8978
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 834 adjacency moved to the
step-781 call that now follows the
file-scheme cookie pin, and section
646's first-party check now expects the
pin instead of its absence.
Verify whole `verify.sh` — section
835 PASS (all 8; first run failed one
count in the new check itself, fixed
and rerun), harness PASS (no FAIL),
Android compile passed, native 127
(NDK gone).
