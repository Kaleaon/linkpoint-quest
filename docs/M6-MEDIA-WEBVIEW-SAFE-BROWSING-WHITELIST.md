# M6 step 784 — media WebViews pin safe browsing whitelist empty

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `b728a5b0ad6cf3a02d048217ade95e209e88549b`
(local `54fbb91eb6579462e844d8423c780453c30e64ce`,
tree `67daa15dcf1e18075ac7f1ea4fc27fdbe672ccb0`
verified local = remote).

## The gap

Safe browsing whitelist was unset
anywhere in the media source (0 hits
for `setSafeBrowsingWhitelist` in
app/src, tools and docs), so nothing
refused a preset list of hosts exempt
from safe browsing the wearer never
chose. The background colour pin
(step 783) and the safe browsing
enabled pin did not cover whitelist
exemptions: enabling safe browsing
says nothing about which hosts are
exempt from it.
`setSafeBrowsingWhitelist` confirmed
in the android-34 android.jar via
javap (public static on WebView).

Survey note: the full public setter
surface of View, ViewGroup, WebView,
WebSettings and CookieManager was
checked in the android-34 android.jar
against app/src, tools and docs.
Already pinned (several in property
form): focusable-in-touch-mode,
haptic/sound feedback, clip-to-
outline, layout mode, save-enabled,
filter-touches-when-obscured,
important-for-autofill/content-
capture, darkening, auto-handwriting,
render-process client. Rejected:
background resource / background
drawable (pinning either after the
step-783 white pin would clear it),
frame content velocity and content
sensitivity (not in android-34),
children drawing order and static
transformations (protected on
ViewGroup), keyed tag, layout
geometry and layout params (parent-
owned), HTTP auth credentials and
data directory suffix (credential /
pre-creation init surfaces).

No host is exempt from safe browsing
by default, so pinning the whitelist
empty cannot change behaviour; this
pin only refuses a preset list of
exempt hosts the wearer never chose.

## The fix

`lockDownSafeBrowsingWhitelist` in
`AndroidMediaDecoderSource.kt` pins
it to an empty list (the platform
default) at creation. It runs on the
standing WebView path (before
JavaScript is enabled, after
`lockDownBackgroundColor`) and the
throwaway new-window transport path,
like the steps 591-783 lockdowns
(app-global, idempotent, like the
cookie pins of steps 780-781).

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

Harness section 838, 8 checks, 9002
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 837 adjacency moved to the
step-784 call that now follows the
background colour pin.
Verify whole `verify.sh` — section
838 PASS (all 8), harness PASS
(no FAIL), Android compile passed,
native 127 (NDK gone).
