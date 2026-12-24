# M6 step 771 — media WebViews pin render priority to normal

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `4e8d7be608afd801a76860543bc935afe8377f9d`
(local `a28d53ccced08d2d55f8d7d4a0e33c2f61d97b96`,
tree `77f18010680f08370426d9f2f562018596d084fc`
verified local = remote).

## The gap

Render priority was unset anywhere in
the media source, so nothing refused a
preset rendering priority the wearer
never chose. The user-agent string pin
(step 770) and the rendering pins did
not cover it. `setRenderPriority`
confirmed in the android-34 android.jar
via javap.

## The fix

`lockDownRenderPriority` in
`AndroidMediaDecoderSource.kt` pins it
to `WebSettings.RenderPriority.NORMAL`
(the platform default) at creation. It
runs on the standing page (before
JavaScript is enabled, after
`lockDownUserAgentString`) and the
throwaway new-window transport, like
the steps 591-770 lockdowns.

Shell-owned only; no trunk change, so
no SEAM entry is owed.

## Safe, left

- The page's own content: left standing
  deliberately (this pin only refuses a
  preset rendering priority for the
  container; media pages keep loading
  as before).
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
- Text autosizing / layout algorithm /
  font families and sizes: could change
  how authored pages lay out; a later
  survey's / Joe's call, not a chrome
  pin.

## Verification

Harness section 825, 8 checks, 8898
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 824 adjacency moved to the
step-771 call that now follows the
user-agent string pin.
Verify whole `verify.sh` — section 825
PASS (all 8), harness PASS (no FAIL),
Android compile passed, native 127
(NDK gone).
