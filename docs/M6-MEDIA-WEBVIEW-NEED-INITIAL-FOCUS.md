# M6 step 765 — media WebViews pin need-initial-focus on

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `cb034e5251c874fee1660c0a1db4e3ec40bb392e`
(local `e8a9b5d480abaf97646a2724770b4fd9f072c4f2`,
tree `b0c2500a7e70558a4ce38058614c81671729d814`
verified local = remote).

## The gap

Need-initial-focus was unset anywhere
in the media source, so nothing refused
a preset initial-focus behaviour the
wearer never chose. The autofill id pin
(step 764) and the focusable pins did
not cover it. `setNeedInitialFocus`
confirmed in the android-34 android.jar
via javap. View/WebView setters are now
exhausted; this survey moved to
WebSettings.

## The fix

`lockDownNeedInitialFocus` in
`AndroidMediaDecoderSource.kt` pins it
on (the platform default) at creation.
It runs on the standing page (before
JavaScript is enabled, after
`lockDownAutofillId`) and the throwaway
new-window transport, like the steps
591-764 lockdowns.

Shell-owned only; no trunk change, so
no SEAM entry is owed.

## Safe, left

- The page's own content: left standing
  deliberately (this pin only refuses a
  preset initial-focus behaviour for the
  container).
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

Harness section 819, 8 checks, 8850
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 818 adjacency moved to the
step-765 call that now follows the
autofill id pin.
Verify whole `verify.sh` — section
819 PASS (all 8), harness PASS (no
FAIL), Android compile passed, native
127 (NDK gone).
