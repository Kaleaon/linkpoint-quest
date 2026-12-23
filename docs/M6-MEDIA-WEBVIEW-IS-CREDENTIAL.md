# M6 step 711 — media WebViews pin isCredential off

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `d11c44052c860662c587b9267539bd6fa51b5f4c`
(local `7cc33fefe7b449e1a92ed205ad497e9ecb3f5eb1`,
tree `138bd27f860e9bb5699dccffc316556ecd0050ba`
verified local = remote).

## The gap

The credential-field mark was
unset anywhere in the media source,
so a theme or platform style setting
`android:isCredential`
could mark the container as a
credential field, inviting
credential-manager prompts the
wearer never chose. The foreground
gravity pin
(step 710) and the autofill pin did
not cover it.

## The fix

`lockDownIsCredential`
in `AndroidMediaDecoderSource.kt`
pins it at creation to
`setIsCredential(false)`, the platform
default, guarded to API 34+
(`UPSIDE_DOWN_CAKE`; older runtimes
have no such switch). It runs on
the standing page (before JavaScript
is enabled, after
`lockDownForegroundGravity`) and
the throwaway new-window transport,
like the steps 591-710 lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied
  credential-field mark on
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

Harness section 765, 8 checks, 8418
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 764 adjacency moved to the
step-711 call that now follows the
foreground gravity
pin. Whole
`verify.sh` — section 765 all 8 PASS,
no FAIL, harness PASS, Android
compile passed; native 127, NDK gone.
