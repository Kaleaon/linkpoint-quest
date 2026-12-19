# M6 step 511 — inventory, landmark, history and saved-account secrets never ride a toString

UNVERIFIED-ON-DEVICE.

## Survey

Steps 490–510 redacted the login,
capture, keyboard, conversation,
stored-log, script-dialog, friendship,
teleport, inventory-offer, group
notice / invite, group / classified,
membership, title, group-search,
profile, search, avatar-notes and
notecard types. The inventory,
landmark, teleport-history and
saved-accounts types still exposed
their text: `VrInventory` printed the
trunk inventory state (every folder /
item name and description it holds),
`InventoryEntry.Folder` / `.Item` the
folder / item record, and
`InventoryPanelState` the folder title,
entries, a status and the typed filter
query; `GiveRecipientRow` printed the
recipient label, `InventoryGiveSend`
the gifted item, and
`GiveRecipientPanelState` a status plus
filter query; `MoveFolderRow` printed
the destination folder label and
`MoveFolderPanelState` a title, rows,
status, empty text and filter query;
`LandmarkEntry` printed the landmark
name and `LandmarkPanelState` the
entries, a status and filter query;
`TeleportHistoryEntry` printed the
visited region, `TeleportHistory` every
destination, and
`TeleportHistoryPanelState` the
entries, a status and filter query;
`LoginPrefill` printed the saved
username — no password is stored in
that type at all, grid + username only,
checked carefully — and the forget arm,
its first-tap / confirm words and
`SavedAccountsPanelState` carried the
account, a status (which names the
account) and the filter query; and the
task-inventory types printed contents
items (names / descriptions) in the
fetch result, the contents cache, the
copy / move picks, the delete mark /
confirm and the panel state with its
status and filter query. Any log,
status word or bug report interpolating
one of them leaked what the wearer
owns, where they have been, or which
accounts are theirs. Judged public and
left alone: the inventory arms' fixed
refusal reasons ("PROTECTED FOLDER"
and kin — fixed words, no private
text), id-only picks and arms, and the
trunk `InventoryFolder` /
`InventoryItem` / `TaskInventoryItem`
records themselves (vendored; every
shell wrapper around them now stands
redacted, so no shell word reaches
their fields).

## What landed

- `VrInventory` stands its trunk state
  as a redacted folder count;
  `InventoryEntry.Folder` / `.Item`
  stand the record `<redacted>` with
  the id staying; `InventoryPanelState`
  stands folder title, status and
  filter query `<redacted>` and entries
  as a redacted count; arms, pending
  ids, counts, pages and flags stay.
- `GiveRecipientRow` stands its label
  `<redacted>`; `InventoryGiveSend`
  stands the item `<redacted>` with
  item / recipient ids staying;
  `GiveRecipientPanelState` stands
  status and filter query `<redacted>`
  and rows as a redacted count.
- `MoveFolderRow` stands its label
  `<redacted>`; `MoveFolderPanelState`
  stands title, status, empty text and
  filter query `<redacted>` and rows
  as a redacted count.
- `LandmarkEntry` stands its name
  `<redacted>`; `LandmarkPanelState`
  stands status and filter query
  `<redacted>` and entries as a
  redacted count.
- `TeleportHistoryEntry` stands its
  region `<redacted>` (coordinates and
  time stay); `TeleportHistory` and
  `TeleportHistoryPanelState` stand
  entries as a redacted count, the
  panel also status and filter query
  `<redacted>`.
- `LoginPrefill` stands its username
  `<redacted>` (the grid key stays);
  `SavedAccountsForget` stands the
  pending account as redacted presence,
  its `FirstTap` / `Confirm` words the
  account `<redacted>`, and
  `SavedAccountsPanelState` stands
  accounts as a redacted count plus
  status and filter query `<redacted>`.
- `TaskInventoryFetchResult` stands
  sends / items as redacted counts and
  the failure text as redacted
  presence; `VrTaskContents` stands its
  contents map as a redacted count;
  the copy / move `Picked` and delete
  `Marked` / `Confirmed` words stand
  the item `<redacted>` with its id
  staying; `TaskInventoryPanelState`
  stands items as a redacted count plus
  status and filter query `<redacted>`.
- The fields themselves are untouched,
  so the panels, the filters, the
  pickers and the account store read
  the same values.
- Shell-owned files only, so no SEAM
  entry is owed.

## Verification

Harness section 565, 16 checks: every
word hides its text and stands
redacted with ids / counts while the
values still reach their fields; a
list of the types hides every text;
all twenty-six overrides stand in
source. No check claims an inventory,
landmark, history or account was read
on a headset.

## Landing

Step landed Dec 18, 2026: remote
1f07de2cc4ad788f2b942dc3fea4f549719c5de6,
tree 2175173f18135639f52c52e4e03e0fbdc92482f5
verified local = remote, sync gate OK,
standing 422 on ref-create, patch_ref
200, head re-read separately. Verify:
first run passed section 565 with one
unrelated connect timing flake (texture
fetcher); second run passed the harness
(6778 total, section 565's 16 checks
included) and the Android compile stage,
then the native stage stopped exit 127 —
the NDK r27c tree is gone from this VM
(disk cleanup; no download taken,
source-only). This step touches no
native code, so the stages covering
it passed; the native check is owed
once an NDK stands again.
UNVERIFIED-ON-DEVICE.
