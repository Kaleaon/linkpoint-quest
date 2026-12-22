# M6 step 652 — media WebViews pin label-for

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `8cca3d4ea12bb4fc080f4e08a3b7dd0783acbe5b`
(local `abaf8a4e614ee664c22b0946e47593b6d3bda436`,
tree `6d2e9fb0b865390425b9678ace7d5bde2af0a01c`
verified local = remote).

## The gap

Label-for was unset anywhere in the
media source, so a theme or platform
style setting `android:labelFor` could
make the media container the
accessibility label of another view,
lending the object-owner page's
presence to a control it does not name.

## The fix

`lockDownLabelFor` in
`AndroidMediaDecoderSource.kt` pins
`labelFor` to `View.NO_ID` (the
platform default) at creation. It runs
on the standing page (before JavaScript
is enabled) and the throwaway
new-window transport, like the steps
591-651 lockdowns. The page labels only
itself, as authored.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied
  label-for on the container).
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
- Text autosizing / layout algorithm
  and initial-focus semantics: both
  could change how authored pages lay
  out or how the VR keyboard's
  `requestFocus` lands in a field;
  a later survey's / Joe's call, not
  a chrome pin.

## Verification

Harness section 706, 8 checks, 7946
total; `verify.sh` list updated (the
harness file joins the compile line).
Sections 704-705 adjacency / NO_ID
counts moved to the step-652 call that
now follows the traversal-after pin.
Whole `verify.sh`: first run section
706 all 8 passing, failed only on the
stale section-704 NO_ID count (fixed);
rerun harness PASS and the Android
compile passed; native 127, NDK gone.
