# M6 step 690 — media WebViews pin minimum height

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `0f5ebee9e8c57d533daacf659db8cdeab966a39b`
(local `fcae149a71ff739a8389706430675dbc5cd4e754`,
tree `18d74a1b61b0c818afa2141bd9beb2267512ed7d`
verified local = remote).

## The gap

Minimum height was unset anywhere in
the media source, so a theme or platform
style setting `android:minHeight` could
size the container taller than the face
the wearer never chose. The minimum
width pin (step 689) covered only the
width.

## The fix

`lockDownMinimumHeight` in
`AndroidMediaDecoderSource.kt` pins
`minimumHeight` to 0, the platform
default, at creation.
It runs on the standing page (before
JavaScript is enabled, after
`lockDownMinimumWidth`)
and the throwaway new-window transport,
like the steps 591-689 lockdowns. The
page's own rendering is untouched.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied minimum
  height on the container).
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

Harness section 744, 8 checks, 8250
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 743 adjacency moved to the
step-690 call that now follows the
minimum width pin. Whole
`verify.sh`: section 744 all 8 PASS
on every run; the first two runs each
hit one unrelated timing failure
(GetMesh fallback, then texture-fetcher
creation), the third completed —
harness PASS, Android compile passed;
native 127, NDK gone.
