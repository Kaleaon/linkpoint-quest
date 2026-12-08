# M6, step 98 — edit our own first-life about text from VR (Dec 7, 2026)

Landed Dec 7, 2026 (remote 30653126b1b76c32ab23107bfe986489ff3b3ab9). Still
UNVERIFIED-ON-DEVICE: nothing here has run on a Quest.

The first-life tab (step 97,
docs/M6-PROFILE-FIRST-LIFE.md) showed the resident's
real-life words and hid the edit halves there — the
wearer's own first-life text was read-only, the one field
on the tab they could not rewrite. This step closes the
gap: EDIT 1ST LIFE fills the edit band full width on the
first-life tab of our own profile, and the same
AvatarPropertiesUpdate (Low 174) the about and URL edits
ride carries the whole record back with only the
first-life about text new.

## What landed

- The pure-Kotlin `validateOwnFirstLifeAbout` and
  `OWN_PROFILE_FIRST_LIFE_ABOUT_MAX_LENGTH`
  (`app/linkpoint/quest/xr/VrOwnProfileEdit.kt`): the
  first-life about's wire cap is 254 — the update's
  FLAboutText is a Variable 1 field in the builder
  (`.str1(flAboutText.take(254))`), unlike the profile
  about, which is Variable 2 at 4096 — so the first-life
  text is a short line by the grid's own shape, and the
  keyboard trims the draft to 254 as it is typed, like the
  URL's. The refusal is "1ST LIFE UNCHANGED" for a draft
  equal to the cached text; a blank draft is a real edit
  (it clears the first-life about), never a refusal.
- `RegionConnect.updateOwnProfileFirstLifeAbout`
  (`app/linkpoint/quest/session/RegionConnect.kt`): the
  about edit's shape, on the first-life about instead of
  the profile about — a reliable AvatarPropertiesUpdate
  (Low 174) carrying the cached entry's whole record back
  — its image id, first-life image id, about text and
  profile URL unchanged, the publish flags as the reply's
  Flags word read them — with only the first-life about
  text new. False, sending nothing, when not CONNECTED or
  with no circuit.
- The `FIRST_LIFE_ABOUT` keyboard field
  (`app/linkpoint/quest/xr/LoginFormPixels.kt`): no form
  rect, opened from the profile view's first-life tab,
  never from a form tap — the CHAT discipline, like
  PROFILE_ABOUT and PROFILE_URL. Its keyboard label is
  "1ST LIFE".
- The EDIT 1ST LIFE button
  (`app/linkpoint/quest/xr/VrProfilePanel.kt`): full width
  in the edit band, the inspector's REFRESH geometry — the
  same rect RETRY and REFRESH ride, the three never drawing
  together — drawn exactly while the open profile is our
  own AND the first-life tab shows
  (`profileEditFirstLifeVisible`), because the halves hide
  on the first-life tab (step 97) and the band is free
  there. `ProfilePanelHit.EditFirstLifeAbout` hits that
  rect, checked before the halves like RETRY and REFRESH
  (the full-width rect covers them). Lit while the arm is
  latched, so the wearer sees the second tap is the send.
  "EDIT 1ST LIFE" is 13 chars, so it fits the full-width
  rect at value type.
- The activity wiring (`QuestVrActivity.kt`): the
  `ownFirstLifeArmed` / `ownFirstLifeDraft` /
  `ownFirstLifeCursor` arm — the first EDIT 1ST LIFE tap
  latches and opens the keyboard on FIRST_LIFE_ABOUT,
  prefilled with the current first-life about; DONE leaves
  the draft standing with "APPLY 1ST LIFE TO <draft>" /
  "CLEAR 1ST LIFE" / the refusal on the status line; the
  second tap validates and sends through
  `updateOwnProfileFirstLifeAbout`, saying "1ST LIFE
  SAVED" and re-asking the profile on success (the
  dataserver sends no reply to an update), "NOT
  CONNECTED" staying armed on a send with nowhere to go.
  The edit arms are a three-way radio now: latching one
  disarms the other two, so a standing about or URL draft
  can never fire while the wearer types a first-life text,
  and the other way round. The arm stands across a tab
  flip — the button that would send it returns with the
  tab, and latching ABOUT or URL disarms it — and clears
  with the profile at all three close sites (BACK, the
  chat panel closing, the panel close), like the other two
  arms. A tap in the band on the profile tab is silence:
  the dispatch guards on the same tab the renderer draws
  on, the step-97 guards' mirror.

## What is NOT here

- Editing the first-life picture landed as step 100
  (docs/M6-OWN-PROFILE-FIRST-LIFE-PICTURE.md): tap the
  picture box on our own first-life tab, the texture
  picker opens at the Textures folder, and a texture row
  pictures that texture through the same
  AvatarPropertiesUpdate carrying the whole record back
  with only the first-life picture new.
- The publish flags landed as step 99
  (docs/M6-OWN-PROFILE-PUBLISH-FLAGS.md): the PUBLISH /
  MATURE toggles flanking BACK on our own profile's
  BACK row, on both tabs.
- A manual refresh while our own profile is open: landed
  as step 122 (docs/M6-OWN-PROFILE-REFRESH.md) — the
  layout decision this doc owed: the edit band thirds on
  our own profile tab and halves on the first-life tab
  (EDIT 1ST LIFE the left half, REFRESH the right), so the
  refresh rides the band instead of needing a new one.
  EDIT 1ST LIFE no longer fills the band full width: the
  section-152 hit check and the section-151 render check
  were corrected, not weakened, to the halves geometry.
- No trunk file changed, so no SEAM entry is owed. The
  send is the trunk's `avatarPropertiesUpdate` builder,
  already verified field-for-field against Lumiya's
  PackPayload in step 86 — the first-life field rides the
  same builder, so nothing new is verified there.

## Verification

Host-verified by ProbeHarness section 152 (7 checks,
harness 2196 total): the validation (unchanged refused
with "1ST LIFE UNCHANGED", a different draft and a blank
draft both sendable; the 254 cap pinned); the builder
trim (an over-long first-life about trims to 254, body
339); the connect send (a reliable AvatarPropertiesUpdate
carrying the whole record back with only the first-life
about new, body 144, the field order the step-86 check
pins; false before connect); the visibility rule (exactly
while our own first-life tab shows); the hit test (the
full-width band hits EDIT 1ST LIFE while it shows — the
gap between the halves included — and the halves hit
while it hides); the render (EDIT 1ST LIFE draws only on
our own first-life tab, lit while armed, and a peer's
first-life tab renders byte-identical armed or not); the
keyboard field (zero rect, no form field, labelled
"1ST LIFE"). The pre-existing section-151 check "the edit
halves hide on the first-life tab" was corrected, not
weakened: it asserted the band was bare on the first-life
tab, which this step changes on purpose — EDIT 1ST LIFE
fills it full width on our own first-life tab — so it now
probes the gap between the halves (bare on the profile
tab, teal on the first-life tab). Still owed: first run on a Quest.
