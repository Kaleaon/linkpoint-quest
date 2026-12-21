# M6 step 592 — media WebViews refuse mixed content and third-party cookies

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `3ab125443586712c51bdc5417c61e7ffd53227cd`
(local `2a116a057bddc21711069a7717a79308741d6056`,
tree `1b96b84765978f090851861645c4857bd5e3c933`
verified local = remote).

## The gap

Step 591 left mixed content and
third-party cookies. The standing media
WebView kept the platform defaults, so
an https object-owner page — JavaScript
enabled — could pull cleartext
subresources, downgrading the page the
wearer sees, and embedded third parties
could set and read cookies through the
wearer's viewer across every media face.

## The fix

`lockDownNetworkPrivacy` in
`AndroidMediaDecoderSource.kt` pins
`MIXED_CONTENT_NEVER_ALLOW` and calls
`CookieManager.setAcceptThirdPartyCookies(webView, false)`
on every media WebView this source
creates: the standing page (before
JavaScript is enabled) and the throwaway
new-window transport. First-party
cookies still work, so a media page's
own login/session flow is unchanged;
plain http pages load as before (mixed
content is only the https-to-http
downgrade); script and DOM storage
unchanged.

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

## Verification

Harness section 646, 8 checks, 7466
total; `verify.sh` list updated (the
harness file joins the compile line).
Whole `verify.sh`: harness PASS,
Android compile passed, native 127
(NDK gone).
