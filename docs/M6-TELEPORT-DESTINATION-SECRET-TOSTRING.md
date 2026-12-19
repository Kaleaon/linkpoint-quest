# M6 step 526 — teleport destination secrets never ride a toString

UNVERIFIED-ON-DEVICE.

## Survey

Steps 490–525 redacted the login,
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
interaction / coarse-nearby and
search / event panel types. This step
surveyed the remaining panel types
and found the teleport destination
itself still printing whole: the
typed `TeleportForm` (region name and
the three coordinate texts), the
parsed `TeleportDestination`, the
`TeleportPanelState` nesting that
form beside a status line that can
name the destination, and the retry's
stored `TeleportRetryRequest.Location`
(region handle and local position —
the same destination facts step 525
redacted on the search-teleport
targets). Any log, status word or bug
report interpolating one of them — or
the `TeleportRetryState` holding the
stored request — leaked where the
wearer is about to travel. Judged
public and left alone, on the standing
precedents: the landmark / lure retry
words (ids only), the home retry word,
the teleport fetch words (id and
timestamp only), row index / tap
words, the enums, and the non-data
panel classes. Shell-owned files
only, so no SEAM entry is owed; no
vendored trunk type is touched.

## Change

- Four new overrides: `TeleportForm`
  its region and coordinate texts
  redacted (carets stay);
  `TeleportDestination` its region and
  coordinates redacted;
  `TeleportPanelState` its status
  redacted with the form standing
  through its own override (hover,
  counts and flags stay);
  `TeleportRetryRequest.Location` its
  region handle and local position
  redacted, so `TeleportRetryState`
  inherits the redaction.
- The fields themselves are untouched,
  so the form parse, the panel, the
  teleport send and the retry re-send
  read the same values.

## Verification

Harness section 580, 8 checks: every
word hides its values and stands
redacted with carets / counts / flags
while the values still reach their
fields; the retry state inherits the
redaction; landmark / lure ids stay;
a list of the types hides every
region, handle and coordinate; all
four overrides stand in source. No
check claims a teleport ran on a
headset.

## Landing

Step landed Dec 19, 2026: remote
cbfb881e337851ff0e3d98da73f2a38db7120328,
tree e868463d58711ddb060ac7ac584b7dab42f7f875
verified local = remote, sync gate OK,
standing 422 on ref-create, patch_ref
200, head re-read separately. Verify:
one fixed verify.sh run passed section
580 (8 checks, 6938 total) and the
Android compile stage, native exit 127
(NDK gone).
