# M6 step 765 — media WebViews pin need-initial-focus on

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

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
