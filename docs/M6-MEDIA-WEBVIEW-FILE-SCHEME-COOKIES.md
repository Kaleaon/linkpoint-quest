# M6 step 780 — media WebViews pin file-scheme cookies to platform default

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `b1ba88d9266390482cfdc1466b2a1c3da9acb9ca`
(local `0b2a8de9cec91fce86361bdd751f351df7cfc9e3`,
tree `e02300577abe2a49e98cc495e5901b37dbe4df25`
verified local = remote).

## The gap

File-scheme cookies were unset anywhere
in the media source, so nothing refused
a preset file-scheme cookie behaviour
the wearer never chose. The light touch
pin (step 779) and the cookie pins did
not cover it. The full WebSettings
setter survey found the rest already
set, bar font families/sizes and
`blockNetworkLoads` (Joe's call) and
the database-path setters
(implementation-managed), so the survey
moved to the adjacent CookieManager
surface. `setAcceptFileSchemeCookies`
confirmed in the android-34 android.jar
via javap; 0 existing hits in the
source, tools, or docs.

`false` is the documented platform
default. `setAcceptFileSchemeCookies`
is deprecated since API 21, and file
access is already refused on these
WebViews, so pinning the default cannot
change behaviour. (Font families/sizes
and `blockNetworkLoads` were surveyed
again and left as prior steps left
them: layout-affecting / Joe's call,
not chrome pins. The database-path
setters were left too: their defaults
are implementation-managed paths, not
a value this shell should assert.)

## The fix

`lockDownFileSchemeCookies` in
`AndroidMediaDecoderSource.kt` pins it
to false (the platform default, with
`@Suppress("DEPRECATION")` like step
779's `setLightTouchEnabled`) at
creation. It runs on the standing page
path (before JavaScript is enabled,
after `lockDownLightTouch`) and the
throwaway new-window transport path,
like the steps 591-779 lockdowns; the
setter is app-global, so the pin is
idempotent like the service-worker
lockdown. The pin refuses a preset
file-scheme cookie behaviour the
wearer never chose without changing
behaviour.

Shell-owned only; no trunk change, so
no SEAM entry is owed.

## Safe, left

- The page's own content: left standing
  deliberately (this pin only refuses
  a preset file-scheme cookie behaviour
  for the container; media pages keep
  loading as before).
- Font families and sizes: could change
  how authored pages lay out; a later
  survey's / Joe's call, not a chrome
  pin.
- First-party cookie / DOM-storage
  persistence across faces: a later
  survey's call (clearing would break
  media-page sessions).
- Service-worker registration itself /
  worker network loads
  (`blockNetworkLoads`): refusing them
  could break pages whose loads are
  mediated by their worker; a later
  survey's / Joe's call.

## Verification

Harness section 834, 8 checks, 8970
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 833 adjacency moved to the
step-780 call that now follows the
light touch pin.
Verify whole `verify.sh` — section
834 PASS (all 8), harness PASS (no
FAIL), Android compile passed, native
127 (NDK gone).
