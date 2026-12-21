# M6 step 611 — media WebViews refuse the default focus highlight

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `ffb69836ab0d26ee410ed05e3579831af4c0b2f7`
(local `a2fb83974facf223b7c05e916faa3706e77a480a`,
tree `d4c58b50b983870cd20f616c967471034acfa0e1`
verified local = remote).

## The gap

Steps 598-610 pinned the flat chrome
around a media page — long-press,
scrollbars, overscroll, fading edges,
action-mode items, context click — but
the platform's default focus highlight
rode its default. The VR keyboard
`requestFocus()`s the standing WebView
so typed keys land in the page field;
with the highlight enabled, focus can
paint a flat highlight rectangle over
the whole face texture: platform
chrome with no VR meaning, over the
page the wearer (and everyone looking
at the face) sees.

## The fix

`lockDownFocusHighlight` in
`AndroidMediaDecoderSource.kt` pins
`setDefaultFocusHighlightEnabled(false)`
(API 26+, under minSdk 29). It runs on
the standing page (before JavaScript
is enabled) and the throwaway
new-window transport, like the steps
591-610 lockdowns. Focus itself, taps,
drag-scroll and typing work as before,
and the page's own `:focus` styling
still draws — only the platform's
default rectangle is refused.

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

Harness section 665, 8 checks, 7618
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 664's adjacency check moved
to the step-611 call that now follows
the fading-edge pin. Whole `verify.sh`:
harness PASS (section 665 all 8 checks),
Android compile passed,
native 127 (NDK gone).
