# M6 step 691 — media WebViews pin background tint blend mode

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `5f915e838105d0ebb8560bf96cae902f4fd6f0f8`
(local `c99f4ee8a935ef046747a71eef287bb4c03941ed`,
tree `6b1bec90d833b302311c68c3dbf6248224e236e3`
verified local = remote).

## The gap

Background tint blend mode was unset
anywhere in the media source, so a theme
or platform style setting
`android:backgroundTintBlendMode` could
blend the container tint in a mode the
wearer never chose. The tint mode pin
(step 683) covered only the PorterDuff
mode.

## The fix

`lockDownBackgroundTintBlendMode` in
`AndroidMediaDecoderSource.kt` pins
`backgroundTintBlendMode` to
`BlendMode.SRC_ATOP`, the platform
default, at creation.
It runs on the standing page (before
JavaScript is enabled, after
`lockDownMinimumHeight`)
and the throwaway new-window transport,
like the steps 591-690 lockdowns. The
page's own rendering is untouched.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied blend
  mode on the container).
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

Harness section 745, 8 checks, 8258
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 744 adjacency moved to the
step-691 call that now follows the
minimum height pin. Whole
`verify.sh`: section 745 all 8 PASS
on both runs; the first run hit one
unrelated timing failure (connect
failed re-enter), the second completed
— harness PASS, Android compile passed;
native 127, NDK gone.
