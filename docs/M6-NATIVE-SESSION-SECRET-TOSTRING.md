# M6 step 519 — native-bridge facts / session secrets never ride a toString

UNVERIFIED-ON-DEVICE.

## Survey

Steps 490–518 redacted the login,
capture, keyboard, conversation,
stored-log, script-dialog, friendship,
teleport, inventory-offer, group
notice / invite, group / classified,
membership, title, group-search,
profile, search, notes, notecard,
inventory, landmark, teleport-history,
saved-account, radar, mute-list,
object-inspect, pay, transactions,
objects, parcel, estate, media, wear,
outfit, animation, gesture, worn-mesh,
attachment-texture, render-plan and
xr / scene-draw types. This step
surveyed the native-bridge facts /
session types named next. Every native
facts record still printed its
free-text reason word verbatim —
`XrCopyFacts`, `XrFaceSampleFacts`
(whose step-497 override kept it),
`XrFaceCreateFacts`, the Filament
engine / platform facts and call
facts, `XrFrameCallFacts` /
`XrFrameWaitFacts` /
`XrFrameEventsFacts`, `XrLoaderFacts`,
`XrQuadFacts` / `XrQuadCallFacts`,
`XrSampleCreateFacts`,
`XrSessionAttachFacts` /
`XrSessionCallFacts` and
`XrSwapchainFacts` /
`XrSwapchainCallFacts` — and several
printed more: the loader and attach
facts the runtime and system names
(the headset identity step 518
redacted in `QuestProbeReport`), the
loader the extension list whole, the
engine facts the raw native engine /
swapchain pointers, the create /
attach facts their config words
(data source, body joint set, view
config), and the swapchain facts the
views whole. On the session side,
`GroupMemberDataResult` printed the
members whole (ids, titles, online /
last-login words, powers),
`FolderContents` the folders and items
whole (names, descriptions, asset
ids), and `MediaClickPoint` the
wearer's click point. Any log, status
word or bug report interpolating one
of them leaked the headset, the native
layer's own words, who is in the
wearer's groups, what is in their
inventory, and where they clicked.
Judged public and left alone, on the
standing precedents: the media seek /
volume values (`MediaControlCommand`,
`MediaSeekDecision`, the decoder
`Seek` / `SetVolume` — step 514 kept
volume and seek seconds in the decoder
`Start` and position in
`MediaDecoderPosition`), `Stop` /
`Pause` / `Resume` (key and enum),
`MediaDecoderSize`, `MediaYuvPlane`
(byte-array identity and strides),
`RegionInfo` and the
`RegionConnectResult` / `RegionChange`
/ `RegionLookup` results (step 493
judged them token-free; host, handle
and position stay in the crossing
facts), `TerrainLayerChunk` (type,
byte-array identity, sequence),
`VrViewerTime` (sun / environment
values, array identities),
`XrFrameQuadLayer` (array identities,
image index, panel size),
`XrSwapchainView` / `Image`,
`XrSamplePose` and the hand / body
joint samples (array identities,
validity — step 518), the enums, and
the non-data session / bridge classes,
which carry no generated toString.
Shell-owned files only, so no SEAM
entry is owed; the vendored trunk's
`GroupMember` / `InventoryFolder` /
`InventoryItem` records are untouched,
their shell wrappers redacted.

## Change

- Every native facts record stands its
  reason `<redacted>`; kinds, result
  codes, timestamps, dimensions,
  counts and flags stay.
- `XrLoaderFacts` and
  `XrSessionAttachFacts` stand the
  runtime / system names as redacted
  presence; the loader stands the
  extensions as a redacted count, the
  attach facts the view config
  `<redacted>`.
- `XrFilamentEngineFacts` /
  `XrFilamentEngineSwapchainFacts`
  stand the raw pointers `<redacted>`.
- `XrFaceCreateFacts` /
  `XrSampleCreateFacts` stand the
  data-source / joint-set words as
  redacted presence.
- `XrSwapchainFacts` stands the views
  as a redacted count.
- `GroupMemberDataResult` stands the
  members as a redacted count; group
  id and member count stay.
- `FolderContents` stands folders and
  items as redacted counts; folder id
  stays.
- `MediaClickPoint` stands both
  coordinates `<redacted>`.
- The fields themselves are untouched,
  so the bridges, session and media
  paths read the same values.

## Verification

Harness section 573, 14 checks: every
word hides its values and stands
redacted with counts / kinds / flags
while the values still reach their
fields; a list of the types hides
every value; all twenty-two overrides
stand in source. No check claims a
native call ran on a headset.

## Landing

Step landed Dec 19, 2026: remote
afd647c313498382850ca79836e7ad234619943b,
tree e57f1d90ed8305cd11ef5ac7713833dbb63de03a
verified local = remote, sync gate OK,
standing 422 on ref-create, patch_ref
200, head re-read separately. Verify:
the first fixed verify.sh run passed
section 573's 14 checks, with two
unrelated timing flakes (connect
failed re-enter, GetMesh fallback) and
two stale override-count checks
expecting the old counts in the media
and xr / scene-draw sections (updated);
the second run passed the harness
whole (6880 total) and the Android
compile stage, then the native stage
stopped exit 127 — the NDK r27c tree
is gone from this VM (disk cleanup; no
download taken, source-only). This
step touches no native code, so the
stages covering it passed; the native
check is owed once an NDK stands
again. UNVERIFIED-ON-DEVICE.
