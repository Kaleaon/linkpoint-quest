# M6 step 506 — inventory offer secrets never ride a toString

UNVERIFIED-ON-DEVICE.

## Survey

Steps 490–505 redacted the login,
capture, keyboard, conversation,
stored-log, script-dialog, friendship
and teleport types. The inventory
offer types still exposed their text:
an `InventoryOfferEntry`
(`quest/xr/VrInventoryOffer.kt`)
printed the offer's text, and
`OfferPanelState`
(`quest/xr/VrOfferPanel.kt`) printed
a status line plus the typed list
filter query and the typed detail
filter query. Any log, status word or
bug report interpolating one of them
— or the log holding the entries, or
an `OfferSend` wrapping an entry —
leaked private text addressed to the
wearer and text the wearer had typed.

## What landed

- `InventoryOfferEntry` overrides
  `toString` with the text standing
  `<redacted>` and the binary bucket
  as a redacted byte count; session /
  sender / object ids, sender name,
  asset type, task flag, answer state
  and arrival time stay. `VrOfferLog`
  and `OfferSend` inherit the
  redaction through the entry.
- `OfferPanelState` overrides
  `toString` with the status and both
  filter queries standing `<redacted>`
  and the listed offers as a redacted
  count; the open offer stands
  redacted through its own override,
  mode / counts / pages / hover /
  error flag stay.
- The fields themselves are untouched,
  so the panel, the filters and the
  answer wire (which echoes the bucket
  verbatim) read the same values.
- Shell-owned files only, so no SEAM
  entry is owed.

## Verification

Harness section 560, 8 checks: both
words hide their text and stand
redacted with ids / counts while the
values still reach their fields; the
log word, the offer-send word and a
list of the types hide every text;
both overrides stand in source.
No check claims an offer was answered
on a headset.

## Landing

Step landed Dec 18, 2026: remote
a37cdd67046375e00e5a1fc946e6e6ccf2a3570f,
tree a298946fe6eab326d7d78069bd12f30b93c09eba
verified local = remote, sync gate OK,
standing 422 on ref-create, patch_ref
200, head re-read separately. Verify:
one run passed the harness (6692 total,
section 560's 8 checks included) and
the Android compile stage, then the
native stage stopped exit 127 — the
NDK r27c tree is gone from this VM
(disk cleanup; no download taken,
source-only). This step touches no
native code, so the stages covering
it passed; the native check is owed
once an NDK stands again.
UNVERIFIED-ON-DEVICE.
