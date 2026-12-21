# M6 step 593 — media WebViews refuse saved form data and passwords

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `72c8ef06d3fda154662afeccaa16b466e50fd99d`
(local `f045e9063b29897ad255e292524411c4a53add99`,
tree `dc5839468fdeed6e2293798055b4ac074dc2fbf1`
verified local = remote).

## The gap

Step 592 left what the WebView saves
from the wearer's own typing. The
standing media WebView kept the
platform form-saving defaults, and the
VR keyboard dispatches real key events
into it — so text typed into an
object-owner page's form could be
saved by the WebView on the headset
and suggested back on a later face or
page, carrying one parcel's typing
into another's. Password saving rode
the same default.

## The fix

`lockDownFormSaving` in
`AndroidMediaDecoderSource.kt` sets
`saveFormData = false` and
`savePassword = false` (both
deprecated platform switches, still
the switches that govern this) on
every media WebView this source
creates: the standing page (before
JavaScript is enabled) and the
throwaway new-window transport.
Typing and submitting work as before;
script, DOM storage and first-party
cookies unchanged.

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
- Geolocation/database platform
  switches: default off, and the
  geolocation prompt is already
  refused; pinning them is a later
  survey's call.

## Verification

Harness section 647, 8 checks, 7474
total; `verify.sh` list updated (the
harness file joins the compile line).
Whole `verify.sh`: harness PASS,
Android compile passed, native 127
(NDK gone).
