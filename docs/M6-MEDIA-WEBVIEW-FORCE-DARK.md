# M6 step 614 — media WebViews refuse view-level force dark

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `cc7f1d477f1c62c5f20f9ab298405b2b0023a91f`
(local `66602bd876c80a00a11ac227bab538deaca02c5b`,
tree `de2d29c7f8b281ae5be011084dc15e3d994e040b`
verified local = remote).

## The gap

Step 607 pinned the WebSettings
darkening switches (algorithmic
darkening on API 33+, force dark below
it) off, so the platform does not
recolor a light media page its owner
never asked to darken. But the
View-level force-dark allowance
(`isForceDarkAllowed`, default allowed,
API 29 — this app's minSdk) is a
separate platform switch, and it rode
its default. It can let the system
darken this view's rendering on a
headset in dark mode, on a face
everyone nearby sees, through a path
the step-607 settings pin never
reached.

## The fix

`lockDownForceDark` in
`AndroidMediaDecoderSource.kt` pins
`isForceDarkAllowed = false`. It runs
on the standing page (before JavaScript
is enabled) and the throwaway
new-window transport, like the steps
591-613 lockdowns. A page that themes
itself dark still does; taps,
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

Harness section 668, 8 checks, 7642
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 667's adjacency checks moved
to the step-614 call that now follows
the obscured-touches pin. Whole
`verify.sh` result recorded in the
session note.
