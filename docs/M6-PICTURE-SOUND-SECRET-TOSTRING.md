# M6 step 527 — picture / sound secrets never ride a toString

UNVERIFIED-ON-DEVICE.

## Survey

Steps 490–526 redacted the login,
capture, keyboard, conversation,
stored-log, script-dialog, friendship,
teleport-invitation, inventory-offer,
group notice / invite, group /
classified, membership, title,
group-search, profile, search, notes,
notecard, inventory, landmark,
teleport-history, saved-account,
radar, mute-list, object-inspect, pay,
transactions, objects, parcel, estate,
media, wear, outfit, animation,
gesture, worn-mesh, attachment-texture,
render-plan, xr / scene-draw,
native-bridge facts / session,
build-config / friends, group /
inventory panel, chat / IM panel,
settings / capture panel, object
interaction / coarse-nearby, search /
event panel and teleport destination
types. This step surveyed the
picture-pick / sound-preview /
object-notice name types named next
and found the picture and sound words
still printing whole: the profile and
first-life picture picks (the picked
texture's name), the profile-picture
cache (its decoded pictures map), the
sound preview state (the previewing
sound's name), and the sound start
tap nesting the whole inventory item
(name and description). Any log,
status word or bug report
interpolating one of them — or a
picture tap word nesting a pick —
leaked what the wearer picked or is
listening to. The object notices
(buy / pay / delete / return / take
confirmed and failed words) were
already redacted at step 513, and the
notice-attachment pick at step 521.
Judged public and left alone, on the
standing precedents: the object arm
words (ids, price and flags only),
the picture folder / clear / filter
tap words, the sound stop / ignore
words, the enums, and the non-data
panel classes. Shell-owned files
only, so no SEAM entry is owed; no
vendored trunk type is touched (the
sound tap redacts at the shell
wrapper, not on the item itself).

## Change

- Five new overrides:
  `ProfilePicturePick` and
  `FirstLifePicturePick` their item
  names redacted (ids stay, the tap
  words inherit); `VrProfilePictures`
  its pictures as a redacted count
  (failed ids stay);
  `SoundPreviewState` its name
  redacted (id and phase stay);
  `SoundPreviewTap.Start` its item
  redacted (item id stays).
- The fields themselves are untouched,
  so the pickers, the picture cache,
  the preview and the status lines
  read the same values.

## Verification

Harness section 581, 8 checks: every
word hides its name and stands
redacted with ids / counts / phase
while the values still reach their
fields; the picture tap words inherit
the redaction; a list of the types
hides every name; all five overrides
stand in source. No check claims a
picture or sound ran on a headset.

## Landing

Step landed Dec 19, 2026: remote
6b4357bf27aaa0da719146f8ab844893ec84e2df,
tree 2e26166882112df3eba6172ec105534581406d2a
verified local = remote, sync gate OK,
standing 422 on ref-create, patch_ref
200, head re-read separately. Verify:
one fixed verify.sh run passed section
581 + Android compile, native exit 127
(NDK gone).
