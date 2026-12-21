# M6 step 600 — media WebViews refuse Android Autofill

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `f5df778f50e9e24840a3e3f410a6e427aa87fa6f`
(local `affc2f30c55b37a8f2278efe9e7c5b86fbefde04`,
tree `900bd55e7310ef744c9fd6e62d0d5cb2aa76ed80`
verified local = remote).

## The gap

Step 593 pinned the media WebViews'
own form-saving and password-saving
switches off. The platform Autofill
framework is a separate path it left
riding its default: Android can offer
to fill, and afterwards ask to save,
what the wearer types into an
object-owner page's fields via the VR
keyboard — a flat prompt the wearer in
VR cannot see or answer, over
credentials meant for that page alone,
and a save into the headset's autofill
store from a page an object owner
chose.

## The fix

`lockDownAutofill` in
`AndroidMediaDecoderSource.kt` pins
`importantForAutofill =
View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS`
on every media WebView this source
creates: the standing page (before
JavaScript is enabled) and the
throwaway new-window transport. The
exclude-descendants form covers the
web form fields the WebView exposes
as its virtual subtree, not just the
view itself. Typing, submitting,
script and DOM storage work as
before; only the platform Autofill
framework is kept out.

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

Harness section 654, 8 checks, 7530
total; `verify.sh` list updated (the
harness file joins the compile line).
Whole `verify.sh`: harness PASS
(7530 checks), Android compile passed,
native 127 (NDK gone).
