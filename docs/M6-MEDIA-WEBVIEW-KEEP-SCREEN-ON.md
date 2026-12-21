# M6 step 629 — media WebViews refuse keep-screen-on

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `7c6ec022d16498b53ef56f91becfa7953d17eadf`
(local `c1a04f67d435a4fd13f6f43f7d0b2a6f37e6021c`,
tree `59ffb445ccdb033302a074f9d41e8904a2bd8418`
verified local = remote).

## The gap

Step 628 refused outline clipping, but
keep-screen-on is a separate power path:
a theme or platform style that enables
it would hold the headset display awake
for as long as a media face exists, even
with the wearer idle or looking away — a
prim face's page has no claim on the
display's power state; the viewer and
the headset own that.

## The fix

`lockDownKeepScreenOn` in
`AndroidMediaDecoderSource.kt` refuses it
(`keepScreenOn = false`). It runs on the
standing page (before JavaScript is
enabled) and the throwaway new-window
transport, like the steps 591-628
lockdowns. Taps, drag-scroll and typing
work as before.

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

Harness section 683, 8 checks, 7762
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 682's adjacency checks moved
to the step-629 call that now follows
the outline-clip pin. Whole `verify.sh`
result recorded in the session note.
