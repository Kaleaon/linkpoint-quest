# M6 step 601 — media WebViews refuse Android content capture

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `1e530b07ab7a728dcda914dcb2ffa80a78b6a9cd`
(local `1440248710ce4424e1e20d86c1a03da8c266de62`,
tree `a149a061e49ad35a5fa8f4034c5fda1ef6afa949`
verified local = remote).

## The gap

Step 600 pinned the media WebViews
out of the platform Autofill
framework. The platform content-
capture service is a separate reader
it left riding its default: Android
can hand the text and structure of
what the wearer sees and types into
an object-owner page via the VR
keyboard to a content-capture
service, outside the page and
outside VR.

## The fix

`lockDownContentCapture` in
`AndroidMediaDecoderSource.kt` pins
`importantForContentCapture =
View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS`
on every media WebView this source
creates: the standing page (before
JavaScript is enabled) and the
throwaway new-window transport. The
exclude-descendants form covers the
web content the WebView exposes as
its virtual subtree, not just the
view itself. The property is API 30,
so the pin is guarded by
`Build.VERSION_CODES.R`; minSdk 29
runtimes have no such service.
Typing, submitting, script and DOM
storage work as before; only the
platform content-capture service is
kept out.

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

Harness section 655, 8 checks, 7538
total; `verify.sh` list updated (the
harness file joins the compile line).
Whole `verify.sh`: harness PASS
(7538 checks), Android compile passed,
native 127 (NDK gone). First run
section 655 passing, failed only an
unrelated kick timing check; second
SIGTERM in Android compile.
