# M6 step 663 — media WebViews pin tag

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `8d0df8c31c15e0e149e2a0b569cadd564d8277b5`
(local `b2cc2e3bb772814ef89aab7ab3b9f4bd4fdff8fa`,
tree `2b6bba33481fca2b43b9b410a5a8764ac94f2148`
verified local = remote).

## The gap

Tag was unset anywhere in the media
source, so a theme or platform style
setting `android:tag` could attach an
arbitrary object to the media container
that later viewer code reading view
tags could mistake for its own marker.

## The fix

`lockDownTag` in
`AndroidMediaDecoderSource.kt` pins
`tag` to null (the platform default)
at creation. It runs on the standing
page (before JavaScript is enabled,
after `lockDownTransitionName`) and
the throwaway new-window transport,
like the steps 591-662 lockdowns. The
container carries no tag.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied tag on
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

Harness section 717, 8 checks, 8034
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 716 adjacency moved to the
step-663 call that now follows the
transition-name pin. Whole `verify.sh`:
harness PASS (section 717 all 8) and
the Android compile passed; native
127, NDK gone.
