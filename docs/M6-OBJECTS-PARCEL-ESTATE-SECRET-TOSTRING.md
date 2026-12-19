# M6 step 513 — objects, parcel and estate secrets never ride a toString

UNVERIFIED-ON-DEVICE.

## Survey

Steps 490–512 redacted the login,
capture, keyboard, conversation,
stored-log, script-dialog, friendship,
teleport, inventory-offer, group
notice / invite, group / classified,
membership, title, group-search,
profile, search, avatar-notes,
notecard, inventory, landmark,
teleport-history, saved-account,
radar, mute-list, object-inspect, pay
and transactions types. The objects,
parcel and estate types still exposed
their text: `PendingBuy` and the two
`BuyNotice` words printed the bought
object's name and amount,
`PendingDelete` / `PendingReturn` /
`PendingTake` and their `Confirmed`
notices the deleted / returned /
taken object's name, `ObjectRow` the
object's hover text, and
`ObjectsPanelState` the rows, the
counts header, a status and the typed
filter query; `ParcelAccessListEntry`
and `ParcelAccessRow` printed who
stands on a parcel's allowed / banned
lists, `VrParcelAccess` the region
and parcel names and both lists
whole, `ParcelAccessAddSearch` /
`ParcelAccessAddReply` the typed add
name and its region,
`ParcelAccessPanelState` the access
state, the resolved names map, the
armed removal row and a status, and
`ParcelReturnArm` the parcel's
region; `ParcelStreamPlan` printed
the stream address, `ParcelMusicPlan`
both stream plans, and
`ParcelMusicPlanResult` the plan and
the seek clock's address;
`VrEstateCovenant` printed the trunk
covenant record (the estate name
inside it) and its region, and
`EstateCovenantPanelState` the
covenant, the owner name and a
status; and `ObjectMediaFetchRequest`
/ `ObjectMediaFetchResult` printed
the media version string and the
fetched entries (their home /
current addresses and whitelists
inside), and `ParcelMediaClickDecision`
the parcel media impl (its home /
current addresses inside). Any log,
status word or bug report
interpolating one of them leaked what
was bought, deleted, returned or
taken, who a parcel allows or bans,
what stream or page a parcel plays,
or whose estate the wearer stands
in. Judged public and left alone:
the id-only object arms and tap words
(delete / return / take / take-copy /
duplicate / delink — object ids only)
and the buy arm / tap words (the
armed price is the object's public
sale price, like the inspector's),
the drag / touch / highlight types
(ids and region coordinates only, the
coarse-nearby precedent),
`ObjectsCounts` (counts only), the
panel hit words (row indexes and
buttons), the enums and layout
objects, `MediaCommandResult` (the
trunk playback state, time and loop
only — no address), the rename /
description-edit files (no types of
their own; their drafts ride the
keyboard types redacted at step 494),
and the trunk `EstateCovenantInfo` /
`MediaEntry` / `MediaVersion` /
`MediaImplState` records themselves
(vendored; every shell wrapper around
them now stands redacted, so no shell
word reaches their fields). The
non-data `ParcelMusicPlayer` /
`ObjectMediaFetchTracker` classes
carry no generated toString.

## What landed

- `PendingBuy` and the two `BuyNotice`
  words stand name and amount
  `<redacted>`; `PendingDelete` /
  `PendingReturn` / `PendingTake` and
  their `Confirmed` notices stand the
  name `<redacted>`; ids, region
  handles and times stay.
- `ObjectRow` stands its hover text
  as redacted presence (the generic
  kind stays); `ObjectsPanelState`
  stands rows as a redacted count and
  header, status and filter query
  `<redacted>`; pages and counts stay.
- `ParcelAccessListEntry` and
  `ParcelAccessRow` stand the listed
  resident `<redacted>` (kind, time
  and flags stay); `VrParcelAccess`
  stands region and parcel names
  `<redacted>` and both lists and the
  pending set as redacted counts
  (an unanswered list still reads
  null); `ParcelAccessAddSearch` /
  `ParcelAccessAddReply` stand the
  typed name and region `<redacted>`
  (the match id stays);
  `ParcelAccessPanelState` stands the
  access state and armed row
  `<redacted>`, names as a redacted
  count, and status `<redacted>`;
  `ParcelReturnArm` stands its region
  `<redacted>`.
- `ParcelStreamPlan` stands its
  address as redacted presence;
  `ParcelMusicPlan` stands both plans
  `<redacted>` (the seek stays);
  `ParcelMusicPlanResult` stands the
  plan `<redacted>` and the seek
  address as redacted presence.
- `VrEstateCovenant` stands the
  record as redacted presence and its
  region `<redacted>`;
  `EstateCovenantPanelState` stands
  covenant, owner name and status
  `<redacted>`.
- `ObjectMediaFetchRequest` stands
  version string and version
  `<redacted>`; `ObjectMediaFetchResult`
  stands entries as a redacted count
  plus version string and version
  `<redacted>`; `ParcelMediaClickDecision`
  stands the impl `<redacted>` (the
  outcome stays).
- The fields themselves are untouched,
  so the objects list, the parcel
  access and music, the covenant view
  and the media fetch read the same
  values.
- Shell-owned files only, so no SEAM
  entry is owed.

## Verification

Harness section 567, 16 checks: every
word hides its text and stands
redacted with ids / counts while the
values still reach their fields; a
list of the types hides every text;
all twenty-six overrides stand in
source. No check claims an object,
parcel or estate was read on a
headset.

## Landing

Step landed Dec 18, 2026: remote
604ffb5b3591a8dfb8d76f05f04e5ee26caeec29,
tree ebfa37c3e02b8949d90e9fed843f266a1b936028
verified local = remote, sync gate OK,
standing 422 on ref-create, patch_ref
200, head re-read separately. Verify:
first run passed section 567 with one
unrelated timing flake (connect falls
back to GetMesh when GetMesh2 is
absent); second run passed the harness
(6811 total, section 567's 16 checks
included) and the Android compile
stage, then the native stage stopped
exit 127 — the NDK r27c tree is gone
from this VM (disk cleanup; no
download taken, source-only). This
step touches no native code, so the
stages covering it passed; the native
check is owed once an NDK stands
again. UNVERIFIED-ON-DEVICE.
