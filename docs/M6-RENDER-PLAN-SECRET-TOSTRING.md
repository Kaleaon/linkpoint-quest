# M6 step 517 — render-plan secrets never ride a toString

UNVERIFIED-ON-DEVICE.

## Survey

Steps 490–516 redacted the login,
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
media, wear, outfit, animation,
gesture, worn-mesh and
attachment-texture types. This step
surveyed the render-plan types named
next. They still exposed their values:
`MediaFrameUpload` printed the media
texture id and decoded frame,
`MediaSelfNavigation` the navigated
and entry addresses whole,
`MediaPlaybackPlan` its impls whole
(the trunk impl carries the home and
current addresses) and playing faces,
`PbrLitPlan` the slot texture ids,
`PbrSlotBinding` and the
`PrimTextureFeed` asset / media words
their texture ids, `ResolvedFace` the
appearance, resolved PBR values and
raw colour, and `WorldSnapshot` /
`SyncCreate` / `SyncPlan` the region
objects whole (ids, poses, media
entries inside), overrides, base
materials, media frames and the parcel
media id. Any log, status word or bug
report interpolating one of them
leaked what is playing, where it was
navigated, and what stands around the
wearer. Judged public and left alone:
`MediaFaceKey` (an object id and face
index — ids stay), `SceneLightPlan`
and `ReflectionsPlan` (array identities
and intensities / fingerprints / sizes
only), `IblEnvironment` /
`WorldEnvironment` (array identities,
water height, non-data nested fields),
`WorldStats` (counts), `SyncUpdate`
(a local id and a transform array
identity), `ZeroCopySession` (engine /
swapchain identities and a lambda),
the enums, and the non-data sky /
terrain / water plan classes, which
carry no generated toString.
Shell-owned files only, so no SEAM
entry is owed; the vendored trunk's
`MediaImplState`, `FaceAppearance`,
`ResolvedPbr` and `SimObject` records
are untouched, their shell wrappers
redacted.

## Change

- `MediaFrameUpload` stands the media
  texture id and frame `<redacted>`;
  background colour and clear flag
  stay.
- `MediaSelfNavigation` stands both
  addresses `<redacted>`.
- `MediaPlaybackPlan` stands impls and
  playing faces as redacted counts;
  refused count stays.
- `PbrLitPlan` stands colours as
  redacted counts, KHR transforms
  `<redacted>` and slot texture ids as
  redacted presence; variant, factors,
  cutoff, flags stay.
- `PbrSlotBinding` stands the texture
  id and KHR transform `<redacted>`;
  slot stays.
- `PrimTextureFeed.Asset` / `.Media`
  stand the texture id `<redacted>`.
- `ResolvedFace` stands appearance,
  PBR values and raw colour as
  redacted presence; blend flags stay.
- `WorldSnapshot` stands objects,
  overrides, base materials, media
  faces and media frames as redacted
  counts and environment / parcel
  media id as redacted presence;
  version stays.
- `SyncCreate` stands object and faces
  `<redacted>`, transform / overrides /
  materials / media faces as redacted
  counts and the parcel media id as
  redacted presence; signature stays.
- `SyncPlan` stands creates, updates
  and destroys as redacted counts and
  environment as redacted presence;
  stats and flags stay.
- The fields themselves are untouched,
  so planning, feeding and syncing read
  the same values.

## Verification

Harness section 571, 12 checks: every
word hides its values and stands
redacted with counts / flags while the
values still reach their fields; a
list of the types hides every value;
all eleven overrides stand in source.
No check claims a frame was drawn on
a headset.

## Landing

Step landed Dec 19, 2026: remote
84c9c7349e154180675afaec9b7ad208c27ec843,
tree d6258afc6545a6ab09bfb58e0fe6596460efc3b4
verified local = remote, sync gate OK,
standing 422 on ref-create, patch_ref
200, head re-read separately. Verify:
the fixed verify.sh run passed the
harness (6852 total, section 571's 12
checks included) and the Android
compile stage, then the native stage
stopped exit 127 — the NDK r27c tree
is gone from this VM (disk cleanup;
no download taken, source-only). This
step touches no native code, so the
stages covering it passed; the native
check is owed once an NDK stands
again. UNVERIFIED-ON-DEVICE.
