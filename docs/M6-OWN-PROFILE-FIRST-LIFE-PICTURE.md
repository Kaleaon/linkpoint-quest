# M6, step 100 — edit our own first-life picture from VR (Dec 7, 2026)

Landed Dec 7, 2026 (remote 0170641e69fbf23e4dc1bb03158aa196d6caffff). Still
UNVERIFIED-ON-DEVICE: nothing here has run on a Quest.

The first-life tab (step 97,
docs/M6-PROFILE-FIRST-LIFE.md) showed the resident's
first-life picture and the first-life about became
rewritable in step 98 — but the picture itself stayed
read-only: the update already carried `flImageId`, and
no picker existed for it in VR. This step closes the
gap: a tap on the picture box while our own first-life
tab shows opens a texture picker, and a texture row
pictures that texture through the same
AvatarPropertiesUpdate (Low 174) the text edits ride,
carrying the whole record back with only the
first-life picture new.

## What landed

- The pure-Kotlin `VrFirstLifePicture` model
  (`app/linkpoint/quest/xr/VrFirstLifePicture.kt`): the
  Textures system folder (`TEXTURES_FOLDER_TYPE` 0,
  `FT_TEXTURE` — the `llfoldertype.h` table the base's
  `InventoryOrphans` cites, where the folder type
  mirrors the asset type exactly as the Landmarks
  folder's 3 mirrors `AT_LANDMARK` and the
  calling-card folder's 2 mirrors its type;
  linkpoint-base's own mock grid builds the "Textures"
  folder with typeDefault 0) and the texture asset type
  (`TEXTURE_ASSET_TYPE` 0, `AT_TEXTURE` — the trunk's
  `InventoryItem` table) + `firstLifePictureRows` (the
  open folder's entries as move-picker rows — folders
  first, then textures, each sorted by name; a
  non-texture item never appears, and a texture with no
  asset id never appears either — the animations list's
  discipline) + `FirstLifePictureTap` (Folder / Picture
  / Unknown) + `firstLifePictureTap` (the folder check
  wins; a texture row pictures by its asset id, never
  its name; anything else is unknown — the tap is spent,
  never a guess) + `validateFirstLifePicture` (refusing
  only the picture the grid already shows, "PICTURE
  UNCHANGED", by asset id, never by name).
- `RegionConnect.updateOwnProfileFirstLifePicture`
  (`app/linkpoint/quest/session/RegionConnect.kt`): the
  about / URL / first-life-about edits' shape, on the
  first-life picture instead of a text field — a reliable
  AvatarPropertiesUpdate (Low 174) carrying the cached
  entry's whole record back — its image id, about text,
  first-life about text and profile URL unchanged, the
  publish flags as the reply's Flags word read them —
  with only the first-life picture new, the picked
  texture's asset id. False, sending nothing, when not
  CONNECTED or with no circuit.
- The picture box as a hit
  (`app/linkpoint/quest/xr/VrProfilePanel.kt`):
  `ProfilePanelHit.Picture` + `profileEditFirstLifePictureVisible`
  (exactly while the open profile is our own AND the
  first-life tab shows, with a record on show) — the box
  is the stock viewer's own affordance: tap the picture
  to change it. The box wears the hover outline while
  the picker is one tap away, so the wearer sees it is
  tappable before tapping it; a peer's box never wears
  it — the box is display-only there. The profile tab's
  box opens the profile picture picker instead (M6 step
  101 — docs/M6-OWN-PROFILE-PICTURE.md). The box rect overlaps no
  other hit, so its position in `hitAt` is only a guard.
- The activity wiring (`QuestVrActivity.kt`): the
  first-life picture picker state (`firstLifePictureOpen`
  / `firstLifePictureFolderId` / `firstLifePicturePage` /
  `firstLifePictureStatus` / `firstLifePictureStatusError`
  / `firstLifePictureLoadingFolder`, the notice-attach
  picker's shape) + the pixels-provider branch over the
  profile view (the move-folder picker's shape — title
  "1ST LIFE PICTURE", nine rows a page, "LOADING..."
  while the folder's fetch is in flight, "NO INVENTORY"
  when login carried none) + the click-dispatch branch
  before the profile's (a folder row opens that folder,
  fetching on demand; a texture row pictures it and
  closes the picker back to the profile view; PREV /
  NEXT walk the pages; BACK closes it with nothing
  picked) + `openFirstLifePicturePicker` (the Textures
  folder when the skeleton knows it, the root otherwise;
  "NO INVENTORY" on the profile's status line when
  login carried none) + `openFirstLifePictureFolder`
  (the notice-attach folder opener's shape) +
  `setFirstLifePictureFromPicker` (the publish toggles'
  one-tap shape: the refusal on the picker's status
  line, the in-place `flImageId` update so the box
  fetches the new picture the same frame, "PICTURE
  SAVED" on the profile's status line, then the
  profile re-ask so the panel shows the grid's record
  once it lands — the dataserver sends no reply to an
  update; a tap while a request is in flight is inert)
  + the picker clearing with the profile at all three
  close sites (BACK, the chat panel closing, a fresh
  login).

## What is NOT here

- Editing the profile picture (`imageId`): landed as
  step 101 (docs/M6-OWN-PROFILE-PICTURE.md) — the same
  picker shape, a different field.
- Clearing the first-life picture (back to the zero id):
  landed as step 102
  (docs/M6-OWN-PROFILE-PICTURE-CLEAR.md) — the CLEAR
  PICTURE row on the same picker.
- No trunk file changed, so no SEAM entry is owed. The
  send is the trunk's `avatarPropertiesUpdate` builder,
  already verified field-for-field against Lumiya's
  PackPayload in step 86 — the first-life picture rides
  the same builder, so nothing new is verified there.

## Verification

Host-verified by ProbeHarness section 154 (10 checks,
harness 2214 total): the folder / asset type constants
(0 / 0, the folder type mirroring the asset type, the
type-lookup finding the skeleton's Textures folder and
missing a fetched one typed -1); the rows (folders
first, then textures only, in name order, with the
inventory view's labels — a texture with no asset id
and a non-texture item never appear); the tap (a folder
row opens, a texture row pictures by asset id, a
non-texture item, a texture with no asset id, and a
stale id are all Unknown; a blank texture name reads
as its asset-type label); the validation (only the
picture the grid already shows is refused, "PICTURE
UNCHANGED"); the connect send (a reliable
AvatarPropertiesUpdate carrying the whole record back
with only the first-life picture new, body 135, the
field order the step-99 check pins; false before
connect); the visibility rule (exactly on our own
first-life tab); the hit test (the box hits only while
the picker is available, and never steals the 1ST LIFE
toggle or BACK); the render (the box wears the hover
outline only on our own first-life tab). Still owed:
first run on a Quest.
