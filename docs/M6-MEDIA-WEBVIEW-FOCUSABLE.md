# M6 step 642 — media WebViews pin focusable

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `9b3c91d7ad0fd125db4fe9a68c80bf6d42eba3da`
(local `8bdcfb8b33a9ad7a257248ab91283293b041fcd6`,
tree `b3f1967d27f7c1dc86322a2adf7731285b142c13`
verified local = remote).

## The gap

Focusable was only set lazily in
`deliverKey`, so a theme or platform
style turning it off would leave a
laser tap on a page field unable to
take focus until the first key arrived.

## The fix

`lockDownFocusable` in
`AndroidMediaDecoderSource.kt` pins
`isFocusable = true` and
`isFocusableInTouchMode = true` at
creation. It runs on the standing page
(before JavaScript is enabled) and the
throwaway new-window transport, like
the steps 591-641 lockdowns. The lazy
set in `deliverKey` stands. Taps,
drag-scroll and typing work as before.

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

Harness section 696, 8 checks, 7866
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 695's adjacency checks moved
to the step-642 call that now follows
the clickable pin. Whole `verify.sh`:
harness PASS and the Android compile
passed; native 127, NDK gone. (First
verify run was killed mid-compile with
no failure output; the second found
the pinned check also matching the
lazy `decoder.webView` set and the
check was anchored; the third passed.)
