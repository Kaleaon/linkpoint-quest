# M6 step 514 — media secrets never ride a toString

UNVERIFIED-ON-DEVICE.

## Survey

Steps 490–513 redacted the login,
capture, keyboard, conversation,
stored-log, script-dialog, friendship,
teleport, inventory-offer, group
notice / invite, group / classified,
membership, title, group-search,
profile, search, avatar-notes,
notecard, inventory, landmark,
teleport-history, saved-account,
radar, mute-list, object-inspect, pay,
transactions, objects, parcel and
estate types. This step surveyed the
area-search, pick-detail and media
types named next. The area-search
types already stood redacted
(`AreaSearchQuery`, `AreaSearchHit`,
`AreaSearchFormState` and
`AreaSearchResultsState`, steps
510–511) and `PickDetailFetch`
carries ids and a time only, while
the pick snapshot / teleport files
carry no types of their own. The
media types still exposed their
text: `MediaClickDelivery` printed
the page address a click stood on,
`MediaControlDecision` and
`MediaClickDecision` the trunk impl
(its home / current addresses
inside), `MediaDecoderPosition` the
decoder's address,
`MediaFaceControls` the position and
history whole, the decoder `Start`
command its start address and
`MediaDecoderReconcile` the ordered
commands whole, the decoder
manager's private `Live` / `Failures`
records the live / failing address,
`MediaHeadProbeRequest` the probed
address, `MediaKeyAction.Char` the
typed character itself,
`MediaKeyDelivery` the page address
and key action, `MediaKeyTarget` the
focused page's address,
`MediaNavigateDecision` the impl and
the candidate / bounce addresses,
`MediaNavigateRequest` the accepted
candidate, `MediaDecoderHistory` the
standing, back and forward
addresses, `MediaHistoryDecision`
the gated target, and
`MediaControlsPanelState` the object
name, the rows and a status. Any
log, status word or bug report
interpolating one of them leaked
what page or stream a face stands
on, where its history points, or a
character typed into a media field.
Judged public and left alone: the
click point and face key (ids and
page coordinates), the control
command / seek decision / decoder
failure / decoder size words
(actions, values, counts and
dimensions only), the remaining
decoder commands (stop / pause /
resume / seek / set-volume — key,
reason and values only), the media
controls panel row (the generic
playback state and position labels,
volume and flags) and its hit words
(face indexes), the enums and layout
object (an enum's toString is its
name), `MediaYuvPlane` (its byte
array prints as an identity, never
its contents), and the trunk
`MediaImplState` record itself
(vendored; every shell wrapper
around it now stands redacted, so no
shell word reaches its fields). The
non-data decoder manager / tracker /
drag-scroll classes carry no
generated toString.

## What landed

- `MediaClickDelivery` stands its
  address `<redacted>`; the key,
  point and phase stay.
- `MediaControlDecision` and
  `MediaClickDecision` stand the
  impl `<redacted>`; the outcome
  stays.
- `MediaDecoderPosition` stands its
  address `<redacted>`; the times
  stay. `MediaFaceControls` stands
  position and history as redacted
  presence; face, state, style,
  volume and flags stay.
- The decoder `Start` command stands
  its address `<redacted>` (key,
  plugin, size and flags stay);
  `MediaDecoderReconcile` stands
  both lists as redacted counts
  (pending counts stay); the private
  `Live` / `Failures` records stand
  their address `<redacted>`.
- `MediaHeadProbeRequest` stands its
  address `<redacted>`.
- `MediaKeyAction.Char` stands the
  character `<redacted>`;
  `MediaKeyDelivery` stands address
  and action `<redacted>`;
  `MediaKeyTarget` stands its
  address `<redacted>`.
- `MediaNavigateDecision` stands the
  impl `<redacted>` and both
  candidate addresses as redacted
  presence; `MediaNavigateRequest`
  stands its address `<redacted>`.
- `MediaDecoderHistory` stands the
  standing address `<redacted>` and
  the back / forward addresses as
  redacted presence (the can-go flags
  stay); `MediaHistoryDecision`
  stands its target as redacted
  presence (move and outcome stay).
- `MediaControlsPanelState` stands
  object name and status
  `<redacted>` and rows as a redacted
  count; hover and the error flag
  stay.
- The fields themselves are untouched,
  so clicks, controls, decoders, keys,
  navigation, history and the panel
  read the same values.
- Shell-owned files only, so no SEAM
  entry is owed.

## Verification

Harness section 568, 12 checks: every
word hides its text and stands
redacted with ids / counts / flags
while the values still reach their
fields; a list of the types hides
every text; all eighteen overrides
stand in source. No check claims
media was read on a headset.

## Landing

Step landed Dec 19, 2026: remote
085ed4b3da84a0529a5f7f96ba00511681569de0,
tree 3b1baf69e88cf0c09bb3797af1d41ea1f67e5dc9
verified local = remote, sync gate OK,
standing 422 on ref-create, patch_ref
200, head re-read separately. Verify:
an initial run stopped at harness
compile (the new section file was not
yet on verify.sh's compile line; wired,
contents only); the next run passed
section 568 with one unrelated timing
flake (kick mid-handshake fails the
connect with the reason); the re-run
passed the harness (6823 total,
section 568's 12 checks included) and
the Android compile stage, then the
native stage stopped exit 127 — the
NDK r27c tree is gone from this VM
(disk cleanup; no download taken,
source-only). This step touches no
native code, so the stages covering
it passed; the native check is owed
once an NDK stands again.
UNVERIFIED-ON-DEVICE.
