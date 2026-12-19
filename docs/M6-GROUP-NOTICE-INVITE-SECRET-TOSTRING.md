# M6 step 507 — group notice and invite secrets never ride a toString

UNVERIFIED-ON-DEVICE.

## Survey

Steps 490–506 redacted the login,
capture, keyboard, conversation,
stored-log, script-dialog, friendship,
teleport and inventory-offer types.
The group notice and group invite
types still exposed their text:
`GroupNoticeEntry`
(`quest/xr/VrGroupNotices.kt`)
printed the notice's subject and
body, and `VrGroupNotices` printed
the trunk summaries with their
subjects; `GroupNoticesPanelState`
and `GroupInvitePanelState` printed
a status line plus both typed filter
queries; `GroupNoticeSendPanelState`
printed the wearer's unsent draft
subject and body, a status and the
typed preview filter query;
`GroupInviteEntry`
(`quest/xr/VrGroupInvite.kt`) printed
the invitation's message; and
`GroupInviteSearch`,
`GroupInviteReply` and
`GroupInviteRolePending` printed the
typed invitee name. Any log, status
word or bug report interpolating one
of them — or the invite log, an
invite send or a notice-attachment
send wrapping an entry — leaked text
addressed to the wearer and text the
wearer had typed.

## What landed

- `GroupNoticeEntry` overrides
  `toString` with subject and body
  standing `<redacted>` (a missing
  body still reads null); group /
  notice ids, sender name, timestamp,
  attachment flag / type / name stay.
  `NoticeAttachmentSend` inherits the
  redaction through the entry.
- `VrGroupNotices` overrides
  `toString` with the summary lists
  and the full notices as redacted
  counts — the trunk summary type is
  vendored and untouched, so the
  store never prints it; the latest
  notice redacts through its own
  override and the attachment answers
  (ids and flags) stay.
- `GroupNoticesPanelState` and
  `GroupInvitePanelState` override
  `toString` with the status and both
  filter queries standing `<redacted>`
  and the listed entries as a redacted
  count; the open entry stands
  redacted through its own override,
  mode / names / counts / pages /
  hover / flags stay.
- `GroupNoticeSendPanelState`
  overrides `toString` with the draft
  subject and body, the status and
  the preview filter query standing
  `<redacted>`; cursors, group and
  attachment names, hover, error flag
  and preview page stay.
- `GroupInviteEntry` overrides
  `toString` with the message text
  standing `<redacted>`; session /
  group / role / transaction ids,
  sender name, fee, offline flag,
  answer state and arrival time stay.
  `VrGroupInviteLog` and
  `GroupInviteSend` inherit the
  redaction through the entry.
- `GroupInviteSearch`,
  `GroupInviteReply` and
  `GroupInviteRolePending` override
  `toString` with the typed name
  standing `<redacted>`; ids, the
  match flag and the send time stay.
- The fields themselves are untouched,
  so the panels, the filters, the
  composer and the answer wires read
  the same values.
- Shell-owned files only, so no SEAM
  entry is owed.

## Verification

Harness section 561, 16 checks: every
word hides its text and stands
redacted with ids / counts while the
values still reach their fields; the
store, log, send and attachment-send
words and a list of the types hide
every text; all nine overrides stand
in source. No check claims a notice
or an invitation was read on a
headset.

## Landing

Step landed Dec 18, 2026: remote
75e456e662d47d608efc2e6792e3f1e1d035cc9d,
tree 58bc62fc0b7ad1184a244288f7a5dc9d3a44a719
verified local = remote, sync gate OK,
standing 422 on ref-create, patch_ref
200, head re-read separately. Verify:
one run passed the harness (6708 total,
section 561's 16 checks included) and
the Android compile stage, then the
native stage stopped exit 127 — the
NDK r27c tree is gone from this VM
(disk cleanup; no download taken,
source-only). This step touches no
native code, so the stages covering
it passed; the native check is owed
once an NDK stands again.
UNVERIFIED-ON-DEVICE.
