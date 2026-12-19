# M6 step 515 — wear, outfit, animation and gesture secrets never ride a toString

UNVERIFIED-ON-DEVICE.

## Survey

Steps 490–514 redacted the login,
capture, keyboard, conversation,
stored-log, script-dialog, friendship,
teleport, inventory-offer, group
notice / invite, group / classified,
membership, title, group-search,
profile, search, avatar-notes,
notecard, inventory, landmark,
teleport-history, saved-account,
radar, mute-list, object-inspect, pay,
transactions, objects, parcel, estate
and media types. This step surveyed
the attachment-point picker, outfit,
wearables, animations and gestures
types named next. They still exposed
their text: `AnimationEntry` and
`GestureEntry` printed the item's
name, `VrWear`, `VrOutfit` and
`VrWearables` their worn item id map
or set whole, `AttachmentPointRow`
its row label, and
`AttachmentPickerPanelState` the
item title, the rows, a status and
the typed filter query. Any log,
status word or bug report
interpolating one of them leaked
what the wearer wears, plays or
activates, or what they typed to
narrow the point list. Judged public
and left alone: `WearKind` and the
picker hit / filter-tap words (enums
and indexes — an enum's toString is
its name), the picker layout object,
and the hover coordinates. Shell-owned
files only, so no SEAM entry is owed.

## Change

- `AnimationEntry` / `GestureEntry`
  stand the name `<redacted>`; the
  item and asset ids stay.
- `VrWear` / `VrWearables` stand the
  worn map as a redacted count (the
  wearables serial stays);
  `VrOutfit` stands the worn
  attachment id set as a redacted
  count.
- `AttachmentPointRow` stands the
  label `<redacted>`; the point id
  stays.
- `AttachmentPickerPanelState`
  stands title, status and filter
  query `<redacted>` and rows as a
  redacted count; page, page count,
  hover, the error flag and the
  listed / matched counts stay.
- The fields themselves are untouched,
  so wearing, playing, activating and
  the picker read the same values.

## Verification

Harness section 569, 9 checks: every
word hides its text and stands
redacted with ids / counts / flags
while the values still reach their
fields; a list of the types hides
every text; all seven overrides
stand in source. No check claims wear
was read on a headset.

## Landing

Step landed Dec 19, 2026: remote
396467f4343792a77a9e55d55f0f0115458c1390,
tree d5fc9fbdad0caacd2ce1f6d9a753ecfa95160b46
verified local = remote, sync gate OK,
standing 422 on ref-create, patch_ref
200, head re-read separately. Verify:
the fixed verify.sh run passed the
harness (6832 total, section 569's 9
checks included) and the Android
compile stage, then the native stage
stopped exit 127 — the NDK r27c tree
is gone from this VM (disk cleanup;
no download taken, source-only). This
step touches no native code, so the
stages covering it passed; the native
check is owed once an NDK stands
again. UNVERIFIED-ON-DEVICE.
