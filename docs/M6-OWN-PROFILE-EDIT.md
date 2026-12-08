# M6, step 86 — edit our own profile's about text from VR (Dec 7, 2026)

Remote: 796257deab94c7612cf2b928c59aee6e3bc62c4b.

Editing our own profile, from VR at last: the profile view
gains EDIT ABOUT, and a tap rewrites the about text the
grid shows for the wearer. The write is the dataserver's
AvatarPropertiesUpdate (Low 174) — the write the flat
viewer owns and VR only read until now (the step-46 doc
named it a later chunk, and step 85's named it again).
Still UNVERIFIED-ON-DEVICE: nothing here has run on a
Quest.

## What landed

- The trunk's `Incoming.AvatarProperties`
  (`app/linkpoint/core/net/Messages.kt`) now carries the
  reply's first-life picture id and first-life about text
  beside the fields it already carried — the decode used to
  read and discard them. Ported field-for-field from
  linkpoint-base's decode, which carries both (plus the
  CharterMember caption the shell does not need) — the
  android trunk discards them, so docs/SEAM.md records the
  divergence. New blob
  `745c145df1075415c376e6ac455cf991bbb5a1f7`.
- The pure-Kotlin `VrOwnProfileEdit` model
  (`app/linkpoint/quest/xr/VrOwnProfileEdit.kt`):
  `OWN_PROFILE_ABOUT_MAX_LENGTH` 4096 (the update's
  AboutText is a Variable 2 field, 4096 in the builder) +
  `allowPublishOf` / `maturePublishOf` (the reply's Flags
  word: bit 0 allow-publish, bit 1 mature-publish) +
  `validateOwnAbout` (refuses only an unchanged draft —
  "ABOUT UNCHANGED"; a blank draft is a real edit, it
  clears the about).
- The region connect's `updateOwnProfileAbout`
  (`RegionConnect`): a reliable AvatarPropertiesUpdate
  (Low 174) carrying the cached entry's whole record back
  — its image id, first-life image id, first-life about
  text and profile URL unchanged, the publish flags as the
  reply's Flags word read them — with only the about text
  new. No trunk change rides the send itself: the trunk's
  `avatarPropertiesUpdate` builder already carried it, and
  it is verified field-for-field against Lumiya's
  `AvatarPropertiesUpdate.PackPayload` — AgentData, then
  ImageID, FLImageID, AboutText as str2, FLAboutText as
  str1, AllowPublish, MaturePublish, ProfileURL as str1,
  reliable, Low 174 (the pack writes -0x52, 174, as its
  low id) — so no SEAM entry is owed for the builder.
- The `PROFILE_ABOUT` keyboard field
  (`LoginFormPixels.kt`): the VR keyboard's field when it
  types our own profile's new about text — a separate field
  from every other draft, so the about never shares state.
  No form rect, opened from the profile view, never from a
  form tap (the zero-rect discipline).
- The profile view's EDIT ABOUT button
  (`VrProfilePanel.kt`): full width in the free band
  between BACK and the status line (y 0.8594..0.9219 — the
  band is 42 px at the default panel size, so one 32 px row
  fits with room on both sides), drawn only while the open
  profile is the wearer's own — a peer's profile leaves
  the band empty, as before — lit while the own-about arm
  is latched. The hit still lands on a peer's profile (the
  rect is geometry, not state); the activity answers it
  with silence, never with an edit.
- The activity's own-about arm (`QuestVrActivity.kt`):
  the role-description edit's shape (M6, step 75) — the
  first EDIT ABOUT tap latches and opens the VR keyboard
  prefilled with the current about, DONE leaves the draft
  standing with the status naming the about to apply (or
  "CLEAR ABOUT" for a blank draft, or the refusal), the
  second tap validates and sends. A sent edit disarms,
  clears the draft, says "ABOUT SAVED", and re-asks the
  profile — the dataserver sends no reply to an update, so
  the panel shows the grid's record once the refresh lands
  (the refresh is best-effort: the send just proved the
  circuit, and a missed one still heals on the next
  reopen, the step-85 rule). The arm disarms on BACK, on
  the chat panel closing, and on a fresh login, like the
  pay / lure / friend-request arms.

## Why the whole record rides back

An AvatarPropertiesUpdate is a whole-record write: the
grid takes every field the message carries, not just the
about. A send that zeroed the first-life image id would
wipe the wearer's first-life picture; a send that blanked
the first-life about would wipe their first-life text;
a send carrying the builder's default publish flags
(allow true, mature false) would flip a wearer who had
opted out of publishing back into search. So the edit
preserves what the reply reported: the image id, the
first-life image id and text (which is why the trunk
decode carries them now), the profile URL, and the two
publish flags read off the reply's Flags word. The flags
mapping is proven, not assumed: Lumiya's own about-edit
fragment (`UserAboutTextEditFragment`) reads `Flags &
0x1` for AllowPublish and `Flags & 0x2` for
MaturePublish before it sends the update, and its
`SLUserProfiles.UpdateAvatarProperties` takes the reply's
ImageID, FLImageID, the new about, the reply's FLAboutText,
the two flag bits and the reply's ProfileURL — the exact
shape this step sends. The picture itself is still not
fetched: the profile picture stays a later chunk.

## Entry point

The wearer opens their own profile the way they open any
member's: a group member list names them like any other
member, so the member detail's PROFILE button (M6, step
67) opens it — OFFER TELEPORT, MUTE, PAY and ADD FRIEND
for themselves refuse as before ("CANNOT OFFER
YOURSELF" / "CANNOT ADD YOURSELF"), and EDIT ABOUT is
the one button that is live for their own id. No second
entry point was added.

## What is NOT here

- The profile picture: the entry carries the image id, but
  the panel is text — fetching the picture over GetTexture
  and drawing it is still a later chunk.
- Editing anything but the about: the first-life text, the
  profile URL and the publish flags ride back unchanged
  this step — editing them from VR is a later chunk.
- A manual refresh while the profile is open: landed as
  step 122 (docs/M6-OWN-PROFILE-REFRESH.md) — the layout
  decision this doc owed: the edit band thirds on our own
  profile tab (EDIT ABOUT / EDIT URL / REFRESH) and halves
  on the first-life tab (EDIT 1ST LIFE / REFRESH), so the
  refresh rides the band instead of needing a new row.

## Verification

Host-verified by ProbeHarness section 140 (9 checks, harness
2076 total). Still owed: first run on a Quest.
