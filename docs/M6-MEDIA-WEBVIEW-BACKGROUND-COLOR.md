# M6 step 783 — media WebViews pin background colour to platform default

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `caeec9620d70dddb9eeaf90d82c2ff812763838a`
(local `ef848fdf53d0c24fa487d87e1041a724ce06d349`,
tree `11bba81d5036fc7ead046cd6e61fb6bb045c7c70`
verified local = remote).

## The gap

Background colour was unset anywhere
in the media source (0 hits for
`setBackgroundColor` in app/src, tools
and docs), so nothing refused a preset
background colour the wearer never
chose. The relative padding pin
(step 782), the background drawable pin
(step 627, `background = null`) and the
drawing-cache background colour pin did
not cover the WebView's own base
background colour.
`setBackgroundColor` confirmed in the
android-34 android.jar via javap.

Survey note: the task candidates were
checked first and were already pinned
(haptic/sound, keep-screen-on,
scrollbar fading/style, fading edges,
focusable/clickable/long/context
clickable, save/duplicate-parent
state, drawing cache, obscured
touches, scroll container, scrollbar
overlays — several in property form);
content sensitivity and static
transformations were rejected (not in
android-34 / protected on ViewGroup).

White is the platform default ("It's
white by default. Pass zero to make
the view transparent."), so pinning it
cannot change behaviour; this pin only
refuses a preset background colour the
wearer never chose.

## The fix

`lockDownBackgroundColor` in
`AndroidMediaDecoderSource.kt` pins it
to `Color.WHITE` (the platform
default) at creation. It runs on the
standing WebView (before JavaScript is
enabled, after `lockDownPaddingRelative`)
and the throwaway new-window transport,
like the steps 591-782 lockdowns.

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

Harness section 837, 8 checks, 8994
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 836 adjacency moved to the
step-783 call that now follows the
relative padding pin.
Verify whole `verify.sh` — section
837 PASS (all 8), harness PASS
(no FAIL), Android compile passed,
native 127 (NDK gone).
