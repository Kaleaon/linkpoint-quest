# M6 step 516 — worn-mesh and attachment-texture secrets never ride a toString

UNVERIFIED-ON-DEVICE.

## Survey

Steps 490–515 redacted the login,
capture, keyboard, conversation,
stored-log, script-dialog, friendship,
teleport, inventory-offer, group
notice / invite, group / classified,
membership, title, group-search,
profile, search, avatar-notes,
notecard, inventory, landmark,
teleport-history, saved-account,
radar, mute-list, object-inspect, pay,
transactions, objects, parcel, estate,
media, wear, outfit, animation and
gesture types. This step surveyed the
worn-mesh / attachment-texture session
types named next. They still exposed
their values: `WornMeshEntry` printed
the worn mesh asset id, the decoded
mesh, the anchor pose and the fetch
error whole, `WornMeshState` its
entries and ready ids whole,
`BakedTextureState` the baked texture
ids, `AttachmentFace` the face
appearance and texture id,
`AttachmentFaceTextureState` the
resolved faces whole, and
`DrawnAttachment` its entry, world
pose and face textures. Any log,
status word or bug report
interpolating one of them leaked what
the wearer wears and where it sits.
Judged public and left alone:
`WornMeshStatus` (an enum — its
toString is its name) and the
non-data resolver / draw classes,
which carry no generated toString.
Shell-owned files only, so no SEAM
entry is owed; the vendored trunk's
`FaceAppearance` record is untouched,
its shell wrapper redacted.

## Change

- `WornMeshEntry` stands the asset id
  `<redacted>` and the decoded mesh,
  anchor pose and error as redacted
  presence; local id, point id and
  status stay.
- `WornMeshState` stands entries,
  ready ids and hidden slots as
  redacted counts; pending / failed
  counts stay.
- `BakedTextureState` stands face ids
  and hidden faces as redacted counts;
  pending / failed counts stay.
- `AttachmentFace` stands appearance
  `<redacted>` and the texture id as
  redacted presence; the hidden flag
  stays.
- `AttachmentFaceTextureState` stands
  faces as a redacted count; pending /
  failed counts stay.
- `DrawnAttachment` stands entry,
  world position and world rotation
  `<redacted>` and face textures as a
  redacted count; scale, rigged and
  bone count stay.
- The fields themselves are untouched,
  so fetching, resolving and drawing
  read the same values.

## Verification

Harness section 570, 8 checks: every
word hides its values and stands
redacted with ids / counts / flags
while the values still reach their
fields; a list of the types hides
every value; all six overrides stand
in source. No check claims a worn
mesh was read on a headset.

## Landing

Step landed Dec 19, 2026: remote
PENDING. UNVERIFIED-ON-DEVICE.
