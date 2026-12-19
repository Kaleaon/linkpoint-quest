# M6 step 521 — group / inventory panel secrets never ride a toString

UNVERIFIED-ON-DEVICE.

## Survey

Steps 490–520 redacted the login,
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
xr / scene-draw, native-bridge facts /
session and build-config / friends
types. This step surveyed the group /
inventory panel types named next.
The earlier words still printed
names: `GroupInviteEntry`,
`GroupNoticeEntry` and
`InventoryOfferEntry` their sender
(the notice its attachment name too),
`GroupMemberRow` / `GroupSearchRow`
their display name, `GroupRoleRow`
its name and title, `GroupLine` its
sender, and the panel states their
group name — `GroupPanelState` its
sessions and lines whole plus its
status, `GroupInvitePanelState` its
group-name map whole,
`GroupMembersPanelState` the
roles-for name, and
`GroupNoticeSendPanelState` its
attachment name. Beside them,
`VrGroupInviteLog`, `VrOfferLog` and
`VrGroupLog` printed their maps
whole, `GroupSession` its group name
and lines, `NoticeAttachment` and the
attachment picker's `Item` tap the
item name, `GroupSearchRow` had no
override at all, the three answer
sends (`GroupInviteSend`, `OfferSend`,
`NoticeAttachmentSend`) nested their
entry, and the four inventory
`Refused` taps (delete / link / move /
rename) printed their status reason.
Any log, status word or bug report
interpolating one of them leaked who
the wearer groups with, who spoke,
and what they hold. Judged public
and left alone, on the standing
precedents: the id / index / armed
taps and panel hit words, the
button-label words (leave / activate /
eject / delete labels are fixed UI
text), the id sets and count maps
(worn / playing ids, member / role
counts, answered attachments,
requested profile ids), `GroupPower`
and its section / power words (the
fixed power catalogue), the
role-assignment sets (ids only), the
enums, and the non-data panel /
session classes. Shell-owned files
only, so no SEAM entry is owed; no
vendored trunk type is touched.

## Change

- Thirteen earlier words tightened:
  sender / display / group / role /
  title / attachment names and the
  group panel's status stand redacted;
  its sessions / lines and the invite
  panel's group names stand as
  redacted counts.
- Fourteen new overrides:
  `VrGroupInviteLog`, `VrOfferLog` and
  `VrGroupLog` stand their maps as
  redacted counts with the latest id
  and unanswered / unread totals;
  `GroupSession` its group name
  redacted and lines as a count;
  `GroupSearchRow`, `NoticeAttachment`
  and `AttachmentTap.Item` their names
  redacted; the three answer sends
  nest their entry through its own
  redacted word; the four inventory
  `Refused` words stand the reason
  redacted.
- Ids, timestamps, counts, modes,
  hover and flags stay. The fields
  themselves are untouched, so the
  panels, logs and wire paths read
  the same values.

## Verification

Harness section 575, 8 checks: every
word hides its values and stands
redacted with counts / kinds / flags
while the values still reach their
fields; a list of the types hides
every value; all twenty-seven
overrides stand in source (fourteen
new, thirteen tightened). Stale
name expectations in the earlier
group / notice-invite / offer /
membership sections were updated to
the tightened words. No check claims
a group or inventory action ran on a
headset.

## Landing

Step landed Dec 19, 2026: remote
ce820e0d6460806fe9273c440f07ffab580c21d9,
tree ccc1c656552b6d6d76f5c8e1d9c11cb9cf3bfd4f
verified local = remote, sync gate
OK, standing 422 on ref-create,
patch_ref 200, head re-read
separately. Verify: the first fixed
verify.sh run stopped at harness
compile on a typing slip in the new
section (fixed); the second was
OOM-killed in kotlinc; the third
passed section 575's 8 checks with
one unrelated timing flake (texture
fetcher) and thirteen stale
name / override-count expectations
in the earlier group / offer /
notice-invite / classified /
membership / inventory sections
(updated); the fourth passed the
harness whole (6897 total) and the
Android compile stage, then the
native stage stopped exit 127 — the
NDK r27c tree is gone from this VM
(disk cleanup; no download taken,
source-only). This step touches no
native code, so the stages covering
it passed; the native check is owed
once an NDK stands again.
UNVERIFIED-ON-DEVICE.
