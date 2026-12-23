# M6 step 712 — media WebViews pin accessibility data sensitive auto

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `1f0e900bfe8e948e5732769ab9e111b39c480661`
(local `3dcd0695e18ba8aceaeca952dbd7d777973cb6aa`,
tree `899d80e496d8f04bee951159ec2490014f7eef34`
verified local = remote).

## The gap

The accessibility data sensitive mark
was unset anywhere in the media source,
so a theme or platform style setting
`android:accessibilityDataSensitive`
could mark the container's data
sensitive (or not) for accessibility
services in a way the wearer never
chose. The credential pin
(step 711) and the
important-for-accessibility pin did
not cover it. (First candidate
content sensitivity was rejected:
its setter is absent from the
API-34 android.jar verify compiles
against.)

## The fix

`lockDownAccessibilityDataSensitive`
in `AndroidMediaDecoderSource.kt`
pins it at creation to
`ACCESSIBILITY_DATA_SENSITIVE_AUTO`,
the platform default, guarded to
API 34+ (`UPSIDE_DOWN_CAKE`; older
runtimes have no such switch). It runs
on the standing page (before
JavaScript is enabled, after
`lockDownIsCredential`) and the
throwaway new-window transport,
like the steps 591-711 lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied
  data-sensitive mark on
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

Harness section 766, 8 checks, 8426
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 765 adjacency moved to the
step-712 call that now follows the
credential pin. Whole
`verify.sh` — section 766 all 8 PASS,
no FAIL, harness PASS, Android
compile passed; native 127, NDK gone.
