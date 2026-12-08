# M6, step 87 — edit our own profile's URL from VR (Dec 7, 2026)

Remote: f7a4fd3bb9e583826c16c82a3b3e04ea98bd2e0b.

Editing our own profile, from VR at last — the second
field: the profile view gains EDIT URL beside EDIT ABOUT,
and a tap rewrites the profile URL the grid shows for the
wearer. The write is the same dataserver's
AvatarPropertiesUpdate (Low 174) step 86 already proved —
no new wire, no new builder, only the URL new. Still
UNVERIFIED-ON-DEVICE: nothing here has run on a Quest.

## What landed

- The pure-Kotlin `VrOwnProfileEdit` model
  (`app/linkpoint/quest/xr/VrOwnProfileEdit.kt`):
  `OWN_PROFILE_URL_MAX_LENGTH` 254 (the update's
  ProfileURL is a Variable 1 field, 254 in the builder) +
  `validateOwnUrl` (refuses only an unchanged draft —
  "URL UNCHANGED"; a blank draft is a real edit, it
  clears the URL). The comparison is exact, not
  normalised: a URL that differs only by a trailing slash
  is a different URL to the grid, so it sends.
- The region connect's `updateOwnProfileUrl`
  (`RegionConnect`): a reliable AvatarPropertiesUpdate
  (Low 174) carrying the cached entry's whole record back
  — its image id, first-life image id, about text and
  first-life about text unchanged, the publish flags as
  the reply's Flags word read them — with only the
  profile URL new. The trunk's builder already carried
  the URL as str1 (take 254), verified field-for-field
  against Lumiya's PackPayload in step 86, so no SEAM
  entry is owed for it.
- The `PROFILE_URL` keyboard field
  (`LoginFormPixels.kt`): no form rect, label "URL", the
  same zero-rect discipline as PROFILE_ABOUT — the
  keyboard opens on it from the profile view, never from
  a form tap.
- The profile view's edit band, now halved
  (`VrProfilePanel.kt`): EDIT ABOUT the left half, EDIT
  URL the right half, the composer's 24 px gap between
  them — drawn only while the open profile is our own,
  each lit while its arm is latched. Both labels fit
  their halves at value type ("EDIT ABOUT" 10 chars,
  "EDIT URL" 8, a half rect 452 px at the default panel
  size).
- The activity's own-URL arm (`QuestVrActivity.kt`):
  first tap latches + opens the keyboard prefilled with
  the current URL, DONE leaves the draft standing with
  the status naming the URL to apply ("APPLY URL TO
  <draft>", "CLEAR URL" for a blank draft, or the
  refusal), second tap sends; "URL SAVED" + a re-ask of
  the profile on success, the dataserver sending no reply
  to an update. "NO PROFILE LOADED" with no entry;
  "URL UNCHANGED" on an unchanged draft; "NOT CONNECTED"
  on a failed send, the arm staying latched. The arm
  disarms on BACK, chat-panel close, and fresh login,
  like the about arm.

## The two edit arms are a two-way radio

The about arm and the URL arm share one keyboard and one
band, so latching one disarms the other — a standing about
draft can never fire while the wearer is typing a URL, and
the other way round. The radio lives in the activity (the
two latch branches clear each other's draft), not in the
pure model: the panel and the wire are what the harness
pins, and the radio is the same shape as the inventory
DELETE / MOVE / RENAME arms (M6, steps 38/40/41). A tap on
EDIT ABOUT while the URL arm stands does not send a stale
about — it latches ABOUT fresh, prefilled with the current
about, the URL draft dropped.

## Why the whole record rides back

The same rule as step 86: an AvatarPropertiesUpdate is a
whole-record write, so the send carries the cached entry's
image id, first-life image id, first-life about text and
publish flags unchanged, with only the URL new. A send
that zeroed the first-life fields would wipe the wearer's
first-life picture and text; a send carrying the builder's
default publish flags would flip a wearer who had opted
out of publishing back into search. The about text rides
back exactly as the reply reported it — editing the URL
never rewrites the about the wearer just set.

## Entry point

The one that already exists: a group member list names the
wearer like any other member, so the member detail's
PROFILE button (M6, step 67) opens it — OFFER TELEPORT,
MUTE, PAY and ADD FRIEND for themselves refuse as before,
and EDIT ABOUT / EDIT URL are the two buttons live for
their own id. No second entry point was added.

## What is NOT here

- The profile picture: the entry carries the image id, but
  the panel is text — fetching the picture over GetTexture
  and drawing it is still a later chunk.
- Editing anything but the about and the URL: the
  first-life text and the publish flags ride back unchanged
  this step — editing them from VR is a later chunk.
- A manual refresh while the profile is open: landed as
  step 122 (docs/M6-OWN-PROFILE-REFRESH.md) — the layout
  decision this doc owed: the edit band thirds on our own
  profile tab (EDIT ABOUT / EDIT URL / REFRESH) and halves
  on the first-life tab (EDIT 1ST LIFE / REFRESH), so the
  refresh rides the band instead of needing a new one.
- The group mask on the object inspector: still
  unrendered — no free band left there either.

## Verification

Host-verified by ProbeHarness section 141 (6 checks, harness
2082 total). Still owed: first run on a Quest.
