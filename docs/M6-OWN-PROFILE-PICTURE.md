# M6, step 101 — edit our own profile picture from VR (Dec 7, 2026)

Landed Dec 7, 2026 (remote 171e0d7e160efffb82f63ce0f03e1b2a2fbed13e). Still
UNVERIFIED-ON-DEVICE: nothing here has run on a Quest.

The profile tab (step 96,
docs/M6-PROFILE-PICTURE.md) showed the resident's
profile picture and the first-life picture became
rewritable in step 100 — but the profile picture
itself stayed read-only: the update already carried
`imageId`, and no picker existed for it in VR. This
step closes the gap: a tap on the picture box while
our own profile tab shows opens a texture picker, and
a texture row pictures that texture through the same
AvatarPropertiesUpdate (Low 174) the text edits ride,
carrying the whole record back with only the profile
picture new.

## What landed

- The profile-picture edit model
  (`app/linkpoint/quest/xr/VrProfilePicture.kt`, the
  step-96 file — the picture's home): the texture
  picker over the move-folder picker's shape, opening
  at the Textures system folder (`TEXTURES_FOLDER_TYPE`
  0, `FT_TEXTURE` — the `llfoldertype.h` table, where
  the folder type mirrors the asset type exactly as the
  Landmarks folder's 3 mirrors `AT_LANDMARK` and the
  calling-card folder's 2 mirrors its type) and the
  texture asset type (`TEXTURE_ASSET_TYPE` 0,
  `AT_TEXTURE` — the trunk's `InventoryItem` table),
  both shared with the first-life picture picker, never
  redefined + `profilePictureRows` (the open folder's
  entries as move-picker rows — folders first, then
  textures, each sorted by name; a non-texture item
  never appears, and a texture with no asset id never
  appears either — the animations list's discipline) +
  `ProfilePictureTap` (Folder / Picture / Unknown) +
  `profilePictureTap` (the folder check wins; a texture
  row pictures by its asset id, never its name;
  anything else is unknown — the tap is spent, never a
  guess) + `validateProfilePicture` (refusing only the
  picture the grid already shows, "PICTURE UNCHANGED",
  by asset id, never by name).
- `RegionConnect.updateOwnProfilePicture`
  (`app/linkpoint/quest/session/RegionConnect.kt`): the
  first-life picture edit's shape, on the profile
  picture instead of the first-life one — a reliable
  AvatarPropertiesUpdate (Low 174) carrying the cached
  entry's whole record back — its first-life picture,
  about text, first-life about text and profile URL
  unchanged, the publish flags as the reply's Flags word
  read them — with only the profile picture new, the
  picked texture's asset id. False, sending nothing,
  when not CONNECTED or with no circuit.
- The picture box as a hit
  (`app/linkpoint/quest/xr/VrProfilePanel.kt`):
  `profileEditProfilePictureVisible` (exactly while the
  open profile is our own AND the profile tab shows,
  with a record on show) — the box is the stock
  viewer's own affordance: tap the picture to change
  it. The two visibility rules are disjoint by tab, so
  `hitAt` reads either flag for the same
  `ProfilePanelHit.Picture` and one tap can never open
  both pickers; the dispatch picks by tab. The box wears
  the hover outline while either picker is one tap away,
  so the wearer sees it is tappable before tapping it;
  a peer's box never wears it — the box is display-only
  there.
- The activity wiring (`QuestVrActivity.kt`): the
  profile picture picker state (`profilePictureOpen` /
  `profilePictureFolderId` / `profilePicturePage` /
  `profilePictureStatus` / `profilePictureStatusError`
  / `profilePictureLoadingFolder`, the first-life
  picture picker's shape) + the pixels-provider branch
  over the profile view (the move-folder picker's shape
  — title "PROFILE PICTURE", nine rows a page,
  "LOADING..." while the folder's fetch is in flight,
  "NO INVENTORY" when login carried none) + the
  click-dispatch branch before the first-life picture
  picker's (a folder row opens that folder, fetching on
  demand; a texture row pictures it and closes the
  picker back to the profile view; PREV / NEXT walk the
  pages; BACK closes it with nothing picked) +
  `openProfilePicturePicker` (the Textures folder when
  the skeleton knows it, the root otherwise; "NO
  INVENTORY" on the profile's status line when login
  carried none) + `openProfilePictureFolder` (the
  notice-attach folder opener's shape) +
  `setProfilePictureFromPicker` (the publish toggles'
  one-tap shape: the refusal on the picker's status
  line, the in-place `imageId` update so the box
  fetches the new picture the same frame, "PICTURE
  SAVED" on the profile's status line, then the
  profile re-ask so the panel shows the grid's record
  once it lands — the dataserver sends no reply to an
  update; a tap while a request is in flight is inert)
  + the picker clearing with the profile at all three
  close sites (BACK, the chat panel closing, a fresh
  login).

## What is NOT here

- Clearing the profile picture (back to the zero id):
  the picker lists textures only, so there is no row
  that clears — a later chunk, like the first-life
  picture's (step 100).
- Clearing the first-life picture (back to the zero id):
  still a later chunk (step 100).
- A manual refresh while our own profile is open: the
  edit band is full — the halves — so it stays a layout
  decision.
- No trunk file changed, so no SEAM entry is owed. The
  send is the trunk's `avatarPropertiesUpdate` builder,
  already verified field-for-field against Lumiya's
  PackPayload in step 86 — the profile picture rides
  the same builder, so nothing new is verified there.

## Verification

Host-verified by ProbeHarness section 155 (10 checks,
harness 2224 total): the picker title ("PROFILE
PICTURE"); the rows (folders first, then textures only,
in name order, with the inventory view's labels — a
texture with no asset id and a non-texture item never
appear); the tap (a folder row opens, a texture row
pictures by asset id, a non-texture item, a texture
with no asset id, and a stale id are all Unknown; a
blank texture name reads as its asset-type label); the
validation (only the picture the grid already shows is
refused, "PICTURE UNCHANGED"); the connect send (a
reliable AvatarPropertiesUpdate carrying the whole
record back with only the profile picture new, body
135, the field order the step-100 check pins; false
before connect); the visibility rule (exactly on our
own profile tab); the hit test (the box hits on either
tab's picker, and never steals the 1ST LIFE toggle or
BACK); the render (the box wears the hover outline on
our own profile tab too, never on a peer's, and still
on our own first-life tab). The section-154 render
check was corrected with it: it pinned the profile tab
box as never outlined, which this step makes false —
it now pins the first-life rule only. Still owed:
first run on a Quest.
