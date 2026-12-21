# M6 step 609 — media WebViews refuse web-contents debugging

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `934ea5e408e0202b41a1893bab1b8fd82c2204e6`
(local `5542f971c7ad2750b0d0382a19b482596a457ac5`,
tree `86e13b535e9a0757a590b8fbe7a1fd540c5d014b`
verified local = remote).

## The gap

Steps 591-608 pinned the media page's
and its service worker's platform
defaults. The web-contents debugging
switch (`WebView
.setWebContentsDebuggingEnabled`) is
neither: it is one app-global static
for every WebView in the app, and it
rode its default. Nothing in the shell
turns it on, but a debug change or a
library initialiser flipping it would
make every object-owner media page —
including what the wearer types into
it via the VR keyboard — inspectable
over the DevTools protocol
(chrome://inspect), outside the page
and outside VR.

## The fix

`lockDownWebContentsDebugging` in
`AndroidMediaDecoderSource.kt` pins
the switch off. It runs on the
standing page (before JavaScript is
enabled) and the throwaway new-window
transport; the switch is app-global
and the pin is idempotent, and the two
media WebViews are this app's only
WebViews, so no other surface is
affected. The page, its script and its
network loads work as before.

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

## Verification

Harness section 663, 8 checks, 7602
total; `verify.sh` list updated (the
harness file joins the compile line).
Whole `verify.sh`: harness PASS
(section 663 all 8 checks),
Android compile passed,
native 127 (NDK gone).
