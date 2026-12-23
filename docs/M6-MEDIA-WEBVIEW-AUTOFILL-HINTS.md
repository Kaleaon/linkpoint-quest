# M6 step 693 — media WebViews pin autofill hints

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `0506788ae87f5876d5c0cc7a0688846f36422d14`
(local `8cc345b75555712688958daf0533e8ccb5f0c26f`,
tree `7db8328fb5f72cd2bc95f05278da4ba102c68605`
verified local = remote).

## The gap

Autofill hints were unset anywhere in
the media source, so a theme or platform
style setting `android:autofillHints`
could label the container for an
autofill service the wearer never chose.
The autofill pin (step 600) excluded
the container from autofill but did not
clear the hints themselves.

## The fix

`lockDownAutofillHints` in
`AndroidMediaDecoderSource.kt` pins the
hints empty, the platform default, at
creation.
It runs on the standing page (before
JavaScript is enabled, after
`lockDownForegroundTintBlendMode`)
and the throwaway new-window transport,
like the steps 591-692 lockdowns. The
page's own rendering is untouched.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses theme-supplied hints on
  the container).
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
- Text autosizing / layout algorithm:
  could change how authored pages lay
  out; a later survey's / Joe's call,
  not a chrome pin.

## Verification

Harness section 747, 8 checks, 8274
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 746 adjacency moved to the
step-693 call that now follows the
foreground blend pin. Whole
`verify.sh`: section 747 all 8 PASS,
no FAIL — harness PASS, Android
compile passed; native 127, NDK gone.
