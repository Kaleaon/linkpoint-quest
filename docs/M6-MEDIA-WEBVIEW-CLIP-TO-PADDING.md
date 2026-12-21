# M6 step 633 — media WebViews clip children to the padded face

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `8566deedb267e78c5839a25a3fa578df61119eb1`
(local `e1b5f3ffb22777467a363ee44d0341f9a85623d3`,
tree `c61412698fdbbed52866ac59503c240d0b0c1a56`
verified local = remote).

## The gap

Step 631 pinned `clipChildren`, but
`clipToPadding` is a separate geometry
path: a theme or platform style that
disables it would let the WebView's
child views paint into its padding
area, escaping the padded bounds of
the prim face the page is pinned to
at 1:1.

## The fix

`lockDownClipToPadding` in
`AndroidMediaDecoderSource.kt` pins it
(`setClipToPadding(true)`). It runs on
the standing page (before JavaScript
is enabled) and the throwaway
new-window transport, like the steps
591-632 lockdowns. Taps, drag-scroll
and typing work as before.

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

Harness section 687, 8 checks, 7794
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 686's adjacency checks moved
to the step-633 call that now follows
the add-states pin. Whole
`verify.sh`: harness PASS and the
Android compile passed; native 127,
NDK gone. (First verify run was
interrupted by a runtime restart
mid-harness-compile; the rerun
completed as above.)
