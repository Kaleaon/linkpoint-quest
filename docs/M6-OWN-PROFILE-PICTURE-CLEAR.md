# M6, step 102 — clear our own profile picture / first-life picture from VR (Dec 7, 2026)

Landed Dec 7, 2026 (remote ad0d731d752ab8e9ee7326e4b513817ddf8f49d9). Still
UNVERIFIED-ON-DEVICE: nothing here has run on a Quest.

The picture pickers (steps 100/101) list textures
only, so there was no row that clears: a resident
who wanted no picture had no way to say so from VR.
This step closes that gap, the named later chunk
both step docs owed: a "CLEAR PICTURE" row stands
first in each picker while the open profile pictures
one, and tapping it sends the same
AvatarPropertiesUpdate (Low 174) the picture edits
ride, carrying the whole record back with only the
picture new — the zero id, the grid's own "no
picture".

## What landed

- The clear row (`app/linkpoint/quest/xr/VrProfilePicture.kt`,
  the step-96 file — the picture's home):
  `CLEAR_PICTURE_ROW_ID` (the all-ones UUID — the grid
  never issues it as an inventory id, so the row can
  never be mistaken for a folder or a texture) +
  `CLEAR_PICTURE_ROW_LABEL` ("CLEAR PICTURE") +
  `validateClearProfilePicture` (refusing only a
  profile with no picture, "NO PICTURE", by id — a
  zero `imageId` is no picture, never a fetch). The
  row and the label are shared by both pickers: one
  sentinel id resolves the row in both tap functions,
  one label draws it in both rows lists.
- `profilePictureRows` / `firstLifePictureRows`
  (the same two files): the `clearVisible` flag
  (default false, so the step-100/101 callers are
  unchanged) prepends the CLEAR row while the open
  profile pictures one. It is the picker's own
  action, not a folder's content, so it lists on an
  unknown folder too — and it counts toward the
  picker's nine rows a page: a full folder gains a
  second page. With no picture to clear the row never
  appears, so the picker is exactly the step-100/101
  picker.
- `ProfilePictureTap.Clear` / `FirstLifePictureTap.Clear`
  (the same two files): the tap functions resolve
  the sentinel first, before any inventory lookup —
  a folder or a texture can never share the id, so
  the order is a guard, not a race.
- `RegionConnect.clearOwnProfilePicture` /
  `clearOwnFirstLifePicture`
  (`app/linkpoint/quest/session/RegionConnect.kt`):
  the step-101 / step-100 update's shape, with the
  zero id as the new picture — a reliable
  AvatarPropertiesUpdate (Low 174) carrying the
  cached entry's whole record back, only the one
  picture new. False, sending nothing, when not
  CONNECTED or with no circuit.
- The activity wiring (`QuestVrActivity.kt`):
  `profilePictureClearVisible` /
  `firstLifePictureClearVisible` (exactly while the
  cached entry's tab picture is not the zero id —
  the pixels provider, the NEXT page count and the
  row dispatch all read the one helper each, so the
  rendered rows and the tapped rows can never
  disagree about the row) + the dispatch's Clear
  arms + `clearProfilePictureFromPicker` /
  `clearFirstLifePictureFromPicker` (the pick's
  one-tap shape: the refusal on the picker's status
  line, the in-flight guard, the cached entry's
  picture id zeroed in place so the box reads NO
  PICTURE the same frame, the picker closing, "PICTURE
  CLEARED" on the profile's status line, then the
  profile re-ask so the panel shows the grid's record
  once it lands — the dataserver sends no reply to an
  update).

## What is NOT here

- A manual refresh while our own profile is open: the
  edit band is full — the halves — so it stays a layout
  decision.
- The group mask on the inspector: no free band left.
- No trunk file changed, so no SEAM entry is owed. The
  send is the trunk's `avatarPropertiesUpdate` builder,
  already verified field-for-field against Lumiya's
  PackPayload in step 86 — the clear rides the same
  builder, so nothing new is verified there.

## Verification

Host-verified by ProbeHarness section 156 (11 checks,
harness 2235 total): the sentinel (the all-ones UUID)
and the label ("CLEAR PICTURE"); the rows (CLEAR first
while a picture stands, absent while there is none, on
both pickers; listing on an unknown folder too);
the paging (nine real rows gain a second page with
the row — the first page carries CLEAR + eight rows,
the second the ninth); the tap (the sentinel resolves
to Clear on both pickers, a folder row still opens);
the validation (only a profile with no picture is
refused, "NO PICTURE", on both fields); the connect
send (a reliable AvatarPropertiesUpdate carrying the
whole record back with only the one picture zeroed,
body 135, the field order the step-100/101 checks pin;
false before connect). Still owed: first run on a
Quest.
