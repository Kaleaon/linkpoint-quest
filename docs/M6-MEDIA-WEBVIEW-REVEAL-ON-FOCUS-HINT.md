# M6 step 699 — media WebViews pin reveal-on-focus hint

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `3c7a306e5928471abf7e71825090516848b10512`
(local `99de2f56e0876d27ea3bb23def423b5565fc7b6e`,
tree `5ccd6a21e392834fc11b7ac45015f012c87dade1`
verified local = remote).

## The gap

Reveal-on-focus hint was unset
anywhere in the media source, so a
theme or platform style setting
`android:revealOnFocusHint` could stop
the container revealing itself on
focus in a way the wearer never chose.
The pivot-y pin (step 698) did not
cover it.

## The fix

`lockDownRevealOnFocusHint` in
`AndroidMediaDecoderSource.kt` pins it
to true at creation (the platform
default). It runs on the standing page
(before JavaScript is enabled, after
`lockDownPivotY`) and the throwaway
new-window transport, like the steps
591-698 lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied hint
  on the container).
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

Harness section 753, 8 checks, 8322
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 752 adjacency moved to the
step-699 call that now follows the
pivot-y pin. Whole `verify.sh`:
section 753 all 8 PASS, no FAIL —
harness PASS, Android compile passed;
native 127, NDK gone.
