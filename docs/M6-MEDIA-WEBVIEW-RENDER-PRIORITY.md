# M6 step 771 — media WebViews pin render priority to normal

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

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
