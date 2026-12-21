# M6 step 591 — media WebViews refuse local file/content access

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `578c8410054deeff98d3d070effa7da5eaea20ad`
(local `4e23d7e190a3b9d4dd56d416f34878152096774d`,
tree `ae2d2c00ca4a8aa3d8735412ab72610623075d02`
verified local = remote).

## The gap

Step 590 left page subresource loads.
Entry URLs refuse `file:`/`content:`
(step 590) and navigation refuses
non-http(s) (step 418), but the standing
media WebView never turned off the
platform's file/content access defaults.
A standing http(s)/`data:` page — object-
owner content, JavaScript enabled — could
still name local files or content
providers as subresources and reach them
through this WebView.

## The fix

`lockDownLocalAccess` in
`AndroidMediaDecoderSource.kt` disables
file access, content access, and both
file-URL origin relaxations
(`allowFileAccessFromFileURLs`,
`allowUniversalAccessFromFileURLs`) on
every media WebView this source creates:
the standing page (before JavaScript is
enabled) and the throwaway new-window
transport. No legitimate media page is a
local file or provider, so nothing the
gates allow changes: http(s)/`data:`/
`blob:` pages and subresources load as
before, script and DOM storage unchanged.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Trunk `Caps.fetch` reply parse:
  vendored, a SEAM divergence if taken;
  the step-588 shell filter is the check.
- Mixed content / third-party cookies:
  platform defaults, a later survey's
  call.

## Verification

Harness section 645, 8 checks, 7458
total; `verify.sh` list updated (the
harness file joins the compile line).
Whole `verify.sh`: harness PASS,
Android compile passed, native 127
(NDK gone).
