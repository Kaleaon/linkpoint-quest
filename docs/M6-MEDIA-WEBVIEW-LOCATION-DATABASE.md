# M6 step 594 — media WebViews refuse geolocation and Web SQL databases

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `4c95fb521c68ae82225427b98d94e0cf8a62e30f`
(local `847da5171a5c5a208ec84b3b40f272c58c2ab624`,
tree `e90e0608e75f932b0ea6a16087556820ca64409d`
verified local = remote).

## The gap

Step 593 left the geolocation/database
platform switches, noting they were
default off and the geolocation prompt
was already refused. Default-off is not
pinned: an object-owner page could still
raise the prompt path (origin handed to
the chrome client, refused there), and
the Web SQL database switch rode its
platform default, so a page's database
could persist on the headset across
faces if the platform default ever
differed.

## The fix

`lockDownLocationDatabase` in
`AndroidMediaDecoderSource.kt` sets
`setGeolocationEnabled(false)` and
`databaseEnabled = false` (deprecated
platform switch, still the switch that
governs this) on every media WebView
this source creates: the standing page
(before JavaScript is enabled) and the
throwaway new-window transport. The
prompt callback still refuses if it ever
fires. Script, DOM storage and
first-party cookies unchanged.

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
- Cache mode / app cache switches:
  a later survey's call.

## Verification

Harness section 648, 8 checks, 7482
total; `verify.sh` list updated (the
harness file joins the compile line).
Whole `verify.sh`: first run OOM-killed
in harness compile; rerun harness PASS,
Android compile passed, native 127
(NDK gone).
