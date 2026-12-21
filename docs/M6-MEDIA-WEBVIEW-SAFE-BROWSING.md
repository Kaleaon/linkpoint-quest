# M6 step 596 — media WebViews pin Safe Browsing on

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `cc85c6689e3e47fadc55ef4cc36813cbfcf70e71`
(local `754006d9c6d6af2c15dbbd3c672823fecc3420d2`,
tree `f2eb1a4daf0f4872a14b2a592f3c526980c3524c`
verified local = remote).

## The gap

Steps 591–595 pinned the media
WebViews' local-access, network-privacy,
form-saving, location/database and cache
switches. The Safe Browsing switch was
left riding its default. The
`onSafeBrowsingHit` handler (step 432)
refuses a flagged page — but it only
fires while `safeBrowsingEnabled` is on,
and that default can be turned off
app-wide by a manifest meta-data entry
(`android.webkit.WebView.EnableSafeBrowsing`).
A known malware or phishing page an
object owner points a face at must be
refused by the handler, not silently
loaded because the switch drifted.

## The fix

`lockDownSafeBrowsing` in
`AndroidMediaDecoderSource.kt` pins
`safeBrowsingEnabled = true` on every
media WebView this source creates: the
standing page (before JavaScript is
enabled) and the throwaway new-window
transport. `minSdk` is 29, past the
API 26 the switch arrived in, so no
version guard is owed. Pages the
platform does not flag load as before;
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

## Verification

Harness section 650, 8 checks, 7498
total; `verify.sh` list updated (the
harness file joins the compile line).
Whole `verify.sh`: harness PASS,
Android compile passed, native 127
(NDK gone).
