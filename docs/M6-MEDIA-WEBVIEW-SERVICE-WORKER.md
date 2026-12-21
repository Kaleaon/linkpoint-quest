# M6 step 608 — media WebView service workers refuse local access and cache

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `fd54742295808a6e57c13e3a7d782895e94d325f`
(local `35f71afafc7ba4178838c50aa3b6e9497ad60f86`,
tree `5b1ca6b039b02c12be527b8320064adb4e2876c0`
verified local = remote).

## The gap

Steps 591/595 pinned file/content
access and the HTTP cache off on the
media page, and steps 592-607 closed
the rest of the page's platform
defaults. A service worker a media
page registers does not run under
the page's settings: it has its own
platform settings object
(`ServiceWorkerWebSettings`, reached
through the app-global
`ServiceWorkerController`), and that
object rode its defaults. Local
access and cached responses through
the worker context were paths the
page pins never reached.

## The fix

`lockDownServiceWorker` in
`AndroidMediaDecoderSource.kt` pins
the worker settings to match the
page: `allowFileAccess` and
`allowContentAccess` false, and
`cacheMode` `LOAD_NO_CACHE`. It runs
on the standing page (before
JavaScript is enabled) and the
throwaway new-window transport; the
settings are app-global and the pin
is idempotent, and the two media
WebViews are this app's only
WebViews, so no other surface is
affected. The page, its script and
its network loads work as before.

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
  survey's / Joe's call. This step
  only brings the worker context
  under the pins already decided for
  the page.

## Verification

Harness section 662, 8 checks, 7594
total; `verify.sh` list updated (the
harness file joins the compile line).
Whole `verify.sh`: first run section
662 passing, failed only a
TeleportFinish timing flake and the
section-649 LOAD_NO_CACHE count the
new worker pin raised to two (count
updated); rerun harness PASS
(section 662 all 8 checks),
Android compile passed,
native 127 (NDK gone).
