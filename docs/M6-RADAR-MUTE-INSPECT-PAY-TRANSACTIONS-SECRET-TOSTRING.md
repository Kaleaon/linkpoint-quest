# M6 step 512 — radar, mute-list, object-inspect, pay and transactions secrets never ride a toString

UNVERIFIED-ON-DEVICE.

## Survey

Steps 490–511 redacted the login,
capture, keyboard, conversation,
stored-log, script-dialog, friendship,
teleport, inventory-offer, group
notice / invite, group / classified,
membership, title, group-search,
profile, search, avatar-notes,
notecard, inventory, landmark,
teleport-history and saved-account
types. The radar, mute-list,
object-inspect, pay and transactions
types still exposed their text:
`RadarDot` / `RadarRow` printed the
resident's name, `RadarPlot` every
dot and resident, and
`RadarPanelState` the rows, a status
and the typed filter query;
`Resident` printed the display name,
`Nameplate` its text and group
sub-text, and `ResidentPresence`
every resident and plate; `VrMute`
printed the muted object / resident /
group id sets (who the wearer has
muted), `MutedObjectRow` the muted
name, and `MuteListPanelState` the
rows, the open row, a status and both
typed filter queries; `MuteListSeed`
printed the trunk mute entries (names
included), the id sets and the raw
downloaded list text, and
`MuteListFetchResult` the seed and
the failure text; `ObjectInspectEntry`
printed the object's name and
description, `VrObjectInspect` every
inspected entry and pay price, and
`ObjectInspectPanelState` the entry,
owner / creator / group names, a
status, the pending buy price and the
typed description filter query;
`PendingPayment` and the four
`PayNotice` words printed the amount
(no memo or payee name is stored in
those types at all, checked — id,
amount and flags only),
`PendingObjectPayment` and the two
`ObjectPayNotice` words the object
name and amount, and
`ObjectPayPanelState` the trunk pay
price, the object name, the selected
amount, the typed custom-amount draft
and a status; and the transactions
types printed the ledger entry's
description (the payment memo),
signed amount and settling balance,
the earned / spent totals, every
ledger entry, each rendered row's
text, the panel's rows, summary,
status and typed filter query, and
`VrBalance` the balance itself. Any
log, status word or bug report
interpolating one of them leaked who
is nearby, who is muted, what was
inspected, or what was paid and to
whom. Judged public and left alone:
the coarse-nearby types
(`CoarseNearbyEntry` / `CoarseYou` /
`CoarseNearby` — ids and region
coordinates only, no name or text),
the panel hit words (row indexes and
the object-pay preset's public button
amount), the enums and layout
objects, the sale price on an
inspected object (a public listing
price, unlike a payment amount), and
the trunk `MuteEntry` /
`ObjectPayPrice` records themselves
(vendored; every shell wrapper around
them now stands redacted, so no shell
word reaches their fields).
`VrLedgerExternal` carries no types —
its serializer writes the stored
ledger line on purpose, which is not
a toString.

## What landed

- `RadarDot` / `RadarRow` stand the
  name `<redacted>`; `RadarPlot`
  stands dots and residents as
  redacted counts; `RadarPanelState`
  stands the plot `<redacted>`, rows
  as a redacted count, and status and
  filter query `<redacted>`; ids,
  distances, counts, pages and flags
  stay.
- `Resident` stands its display name
  `<redacted>`; `Nameplate` stands
  text and sub-text `<redacted>`;
  `ResidentPresence` stands residents
  and nameplates as redacted counts.
- `VrMute` stands its three muted id
  sets as redacted counts;
  `MutedObjectRow` stands its name
  `<redacted>`; `MuteListPanelState`
  stands rows as a redacted count,
  the open row as redacted presence,
  and status and both filter queries
  `<redacted>`.
- `MuteListSeed` stands its id sets
  and entries as redacted counts and
  the raw list text `<redacted>` (the
  crc stays); `MuteListFetchResult`
  stands sends as a redacted count
  and the seed and failure text as
  redacted presence.
- `ObjectInspectEntry` stands name
  and description `<redacted>` (ids,
  masks and the public sale price
  stay); `VrObjectInspect` stands
  entries, loading, failed and pay
  prices as redacted counts;
  `ObjectInspectPanelState` stands
  the entry and pending buy price as
  redacted presence and owner /
  creator / group names, status and
  description filter query
  `<redacted>`.
- `PendingPayment` and the four
  `PayNotice` words stand the amount
  `<redacted>`; `PendingObjectPayment`
  and the two `ObjectPayNotice` words
  stand name and amount `<redacted>`;
  `ObjectPayPanelState` stands the
  pay price, object name, custom
  draft and status `<redacted>` and
  the selected amount as redacted
  presence.
- `TransactionLedgerEntry` stands
  signed amount and description
  `<redacted>` and the settling
  balance as redacted presence;
  `TransactionTotals` stands earned
  and spent `<redacted>` (the count
  stays); `TransactionLedger` stands
  entries as a redacted count;
  `LedgerRow` stands its text
  `<redacted>`; `TransactionsPanelState`
  stands rows as a redacted count
  plus summary, status and filter
  query `<redacted>`; `VrBalance`
  stands the balance as redacted
  presence (unknown still reads
  null).
- The fields themselves are untouched,
  so the radar, the mute list, the
  inspector, the pay panels and the
  ledger read the same values.
- Shell-owned files only, so no SEAM
  entry is owed.

## Verification

Harness section 566, 17 checks: every
word hides its text and amount and
stands redacted with ids / counts
while the values still reach their
fields; a list of the types hides
every text; all thirty overrides
stand in source. No check claims a
radar, mute list, object, payment or
ledger was read on a headset.

## Landing

Step landed Dec 18, 2026: remote
326b01beb8b0ba105129656e2f83e105e48d8378,
tree 50a8b6a508ab59c351bd2cbf4674fbe8e02a3bea
verified local = remote, sync gate OK,
standing 422 on ref-create, patch_ref
200, head re-read separately. Verify:
first run passed section 566 with one
unrelated timing flake (TeleportFinish
event-queue re-enter); second run
passed the harness (6795 total,
section 566's 17 checks included) and
the Android compile stage, then the
native stage stopped exit 127 — the
NDK r27c tree is gone from this VM
(disk cleanup; no download taken,
source-only). This step touches no
native code, so the stages covering
it passed; the native check is owed
once an NDK stands again.
UNVERIFIED-ON-DEVICE.
