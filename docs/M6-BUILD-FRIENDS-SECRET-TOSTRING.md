# M6 step 520 — build-config / friends secrets never ride a toString

UNVERIFIED-ON-DEVICE.

## Survey

Steps 490–519 redacted the login,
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
attachment-texture, render-plan,
xr / scene-draw and native-bridge
facts / session types. This step
surveyed the remaining shell types
named next — build-config / activity /
platform. That area held one leaking
type: `GradleDaemonConfig` printed its
JVM flags whole, config words that can
carry `-D` paths and properties.
`QuestVrActivity` and the platform
classes (sound backend, parcel-music
and stream players, media decoder
source, device-id and trunk-login
bindings) are non-data classes, so
carry no generated toString;
`GradleSdkLevels` is public SDK ints
and `QuestBuildInfo` a version
constant. The login results beside
them still printed the grid's
free-text message (`CoreLoginResult`
`Refused` / `Failed` — step 490
redacted the request, the logged-in
word and the region facts, not these).
With that area otherwise clean, the
step took the next remaining shell
area, the friends types: `FriendRow`
printed the friend's name, `VrFriends`
the friend map whole, `FriendAddSearch`
/ `FriendAddReply` the typed name,
`FriendListPanelState` the rows whole
plus its status and typed filter
query, `FriendRightsPanelState` the
friend's name and status, `VrFriendLog`
the offer map whole, `FriendSend` the
offer nested, and `FriendshipAnswer`
the answerer's name; the step-504
`FriendshipOfferEntry` /
`FriendRequestSend` words still printed
the sender's name. Any log, status
word or bug report interpolating one
of them leaked the build machine's
flags, the grid's words, and who the
wearer's friends are. Judged public
and left alone, on the standing
precedents: `GradleSdkLevels` (SDK
ints), `FriendEntry` (id, rights,
online), `FriendRemove` and its taps
(id, armed flag), `FriendRightsDraft`
(id, rights bits), the panel hit words
(indexes / bits), `LoginFormHover`
(step 518), the enums, and the non-data
activity / platform classes. Shell-owned
files only, so no SEAM entry is owed;
no vendored trunk type is touched.

## Change

- `GradleDaemonConfig` stands its JVM
  flags as redacted presence; the
  derived `prefersIPv4` / `maxHeapMb`
  facts stay.
- `CoreLoginResult.Refused` / `Failed`
  stand the message as redacted
  presence; code and MFA flag stay.
- `FriendRow`, `FriendAddSearch`,
  `FriendAddReply`,
  `FriendRightsPanelState` and
  `FriendshipAnswer` stand names as
  redacted presence (the rights panel
  its status too); ids, timestamps,
  rights and flags stay.
- `VrFriends` and `VrFriendLog` stand
  their maps as redacted counts;
  online / unanswered counts and the
  latest session id stay.
- `FriendListPanelState` stands rows
  as a redacted count and status /
  filter query as redacted presence;
  hover, flags, counts and page stay.
- `FriendSend` nests the offer through
  its own redacted word; accept flag
  and calling-card folder id stay.
- `FriendshipOfferEntry` /
  `FriendRequestSend` (step 504) now
  stand the sender's name as redacted
  presence too, beside the already
  redacted text / message.
- The fields themselves are untouched,
  so the build model, login, friends
  list, panels and wire paths read the
  same values.

## Verification

Harness section 574, 9 checks: every
word hides its values and stands
redacted with counts / kinds / flags
while the values still reach their
fields; a list of the types hides
every value; all fourteen overrides
stand in source (twelve new, two
tightened). The stale step-504 name
expectations and override counts in
the friendship and login sections were
updated to the tightened words. No
check claims a login or a friend
action ran on a headset.
