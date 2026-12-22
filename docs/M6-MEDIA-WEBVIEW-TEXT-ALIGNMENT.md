# M6 step 666 — media WebViews pin text alignment

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `16bb5986e895f624bc9802c2e9a0305fb9ee4ccf`
(local `24d95a99b1439df55e54ca8f5da3ad9e48cbfd45`,
tree `16bcd2f0a463059ec3e1611cc80c752f9c8bb995`
verified local = remote).

## The gap

Text alignment was unset anywhere in
the media source, so a theme or platform
style setting `android:textAlignment`
could force the media container's text
into an alignment the wearer never
chose.

## The fix

`lockDownTextAlignment` in
`AndroidMediaDecoderSource.kt` pins
`textAlignment` to
`View.TEXT_ALIGNMENT_INHERIT` (the
platform default) at creation. It runs
on the standing page (before JavaScript
is enabled, after `lockDownTextDirection`)
and the throwaway new-window transport,
like the steps 591-665 lockdowns.
Alignment inherits from the viewer as
authored; a page's own text alignment
is untouched.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Accessibility services reading the
  page: user-chosen assistive tech,
  left standing deliberately (this pin
  only refuses a theme-supplied text
  alignment on the container).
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

Harness section 720, 8 checks, 8058
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 719 adjacency moved to the
step-666 call that now follows the
text-direction pin. Whole `verify.sh`:
harness PASS (section 720 all 8, no
FAIL) and the Android compile passed;
native 127, NDK gone.
