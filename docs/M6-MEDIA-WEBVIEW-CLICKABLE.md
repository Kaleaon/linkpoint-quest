# M6 step 641 — media WebViews pin clickable

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `23be2434503e910caba269ea574d6f70fbedcf3d`
(local `836e6c18d99096fc7790fa488ae4060f210833b6`,
tree `2133c4fb3b6c212ed3b1bd28a4981f8283d87439`
verified local = remote).

## The gap

Clickable was unset anywhere in the
media source, so a theme or platform
style turning it off would leave the
view not consuming the laser tap's
touch sequence as a click — the page
would see the press but the click
handling the tap relies on could be
swallowed.

## The fix

`lockDownClickable` in
`AndroidMediaDecoderSource.kt` pins
`isClickable = true`. It runs on the
standing page (before JavaScript is
enabled) and the throwaway new-window
transport, like the steps 591-640
lockdowns. Taps, drag-scroll and
typing work as before.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Trunk `Caps.fetch` reply parse:
  vendored, a SEAM divergence if taken;
  the step-588 shell filter is the check.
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
- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately.
- Text autosizing / layout algorithm
  and initial-focus semantics: both
  could change how authored pages lay
  out or how the VR keyboard's
  `requestFocus` lands in a field;
  a later survey's / Joe's call, not
  a chrome pin.

## Verification

Harness section 695, 8 checks, 7858
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 694's adjacency checks moved
to the step-641 call that now follows
the state-list animator pin. Whole
`verify.sh`: harness PASS and the
Android compile passed; native 127,
NDK gone.
