# M6 step 782 — media WebViews pin relative padding to platform default

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `a9302ed59b1148886bc825801fe6281bd51324c6`
(local `9bc6951265ed3e5f04b1f43fc21a826216122921`,
tree `bb0cc6167e10f6418677b797291507e9719ed2a1`
verified local = remote).

## The gap

Relative (start/end) padding was unset
anywhere in the media source (0 hits
for `PaddingRelative` in app/src, tools
and docs), so nothing refused a preset
start/end relative padding the wearer
never chose. The first-party cookie pin
(step 781) and the absolute padding pin
(`setPadding(0, 0, 0, 0)`) did not cover
the relative variant.
`setPaddingRelative` confirmed in the
android-34 android.jar via javap.

Survey note: over-scroll mode was
checked first and rejected — step 599
already pins `OVER_SCROLL_NEVER` in
property form (`webView.overScrollMode`),
so it was never unset.

Zero on every side is the platform
default and matches the absolute pin,
so pinning it cannot change behaviour
in either layout direction; this pin
only refuses a preset relative padding
the wearer never chose.

## The fix

`lockDownPaddingRelative` in
`AndroidMediaDecoderSource.kt` pins it
to zero on every side (the platform
default) at creation. It runs on the
standing WebView (before JavaScript is
enabled, after `lockDownAcceptCookie`)
and the throwaway new-window transport,
like the steps 591-781 lockdowns.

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

Harness section 836, 8 checks, 8986
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 835 adjacency moved to the
step-782 call that now follows the
first-party cookie pin.
Section 676's set-once check now
counts the absolute and relative
setters separately.
Verify whole `verify.sh` — section
836 PASS (all 8; first survey pick
over-scroll rejected as already
pinned, section 676 count fixed and
rerun), harness PASS (no FAIL),
Android compile passed, native 127
(NDK gone).
