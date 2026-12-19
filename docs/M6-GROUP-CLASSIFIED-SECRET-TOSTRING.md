# M6 step 508 — group and classified secrets never ride a toString

UNVERIFIED-ON-DEVICE.

## Survey

Steps 490–507 redacted the login,
capture, keyboard, conversation,
stored-log, script-dialog, friendship,
teleport, inventory-offer and group
notice / invite types. The group
profile / members / roles and
classified types still exposed their
text: `VrGroupProfiles`
(`quest/xr/VrGroupProfile.kt`) printed
the cached group names — which groups
invited the wearer; `GroupMemberRow`
printed the member's title and
last-login date, and `VrGroupMembers`
the trunk members with theirs;
`GroupRoleRow` printed the role's
description and `VrGroupRoles` the
trunk roles with theirs;
`GroupMembersPanelState` and
`GroupRolesPanelState` printed a
status plus their typed filter
queries, the roles panel also the
unsent create-role draft name;
`ClassifiedSearchSearch` printed the
typed search text and
`ClassifiedSearchReply` the trunk ads
with their names;
`ClassifiedSearchPanelState` printed a
status plus the typed filter query;
`ClassifiedDetailPanelState` printed
the ad's detail lines, description
included, plus a status; and
`ClassifiedEditDraft` printed the
unsent name and description drafts.
Any log, status word or bug report
interpolating one of them leaked text
addressed to the wearer, text the
wearer had typed, or a member's
standing in their group. Judged
public and left alone: the classified
search row (name, price, expiry only),
the named group powers (constant
labels), and the role / eject / delete
drafts (masks and ids only).

## What landed

- `VrGroupProfiles` overrides
  `toString` with the names map as a
  redacted count; the requested ids
  stay.
- `GroupMemberRow` overrides
  `toString` with title and last login
  standing `<redacted>`; id, display
  name, online / owner flags and
  contribution stay. `VrGroupMembers`
  stands its trunk member lists as a
  redacted count — the trunk member
  type is vendored and untouched, so
  the store never prints it; the
  counts map stays.
- `GroupRoleRow` overrides `toString`
  with the description standing
  `<redacted>`; id, name, title,
  member count and powers stay.
  `VrGroupRoles` stands its trunk role
  lists as a redacted count; the
  counts map stays.
- `GroupMembersPanelState` overrides
  `toString` with the status and all
  three filter queries standing
  `<redacted>` and the listed members
  and roles as redacted counts; the
  open member stands redacted through
  its own override, names / counts /
  pages / hover / flags stay.
- `GroupRolesPanelState` overrides
  `toString` with the status, the
  unsent create name and both filter
  queries standing `<redacted>` and
  the listed roles and power lines as
  redacted counts; the open role
  stands redacted through its own
  override, names / counts / pages /
  masks / flags stay.
- `ClassifiedSearchSearch` overrides
  `toString` with the typed text
  standing `<redacted>`;
  `ClassifiedSearchReply` stands the
  trunk results as a redacted count.
- `ClassifiedSearchPanelState`
  overrides `toString` with the status
  and filter query standing
  `<redacted>` and the rows as a
  redacted count; pages and flags
  stay.
- `ClassifiedDetailPanelState`
  overrides `toString` with the detail
  lines as a redacted count and the
  status standing `<redacted>`; pages
  and flags stay.
- `ClassifiedEditDraft` overrides
  `toString` with the draft name and
  description standing `<redacted>`;
  the classified id stays.
- The fields themselves are untouched,
  so the panels, the filters, the
  composer and the answer wires read
  the same values.
- Shell-owned files only, so no SEAM
  entry is owed.

## Verification

Harness section 562, 19 checks: every
word hides its text and stands
redacted with ids / counts while the
values still reach their fields; a
list of the types hides every text;
all twelve overrides stand in source.
No check claims a group or a
classified was read on a headset.

## Landing

Step landed Dec 18, 2026: remote
427c551e4a9cace17c85195056919d89b91348ce,
tree cf27d4e86dbc33d79357e724f4b1f362c98ce1d7
verified local = remote, sync gate OK,
standing 422 on ref-create, patch_ref
200, head re-read separately. Verify:
first run passed section 562 with one
unrelated connect timing flake
(teleport listeners); second run
passed the harness (6727 total,
section 562's 19 checks included) and
the Android compile stage, then the
native stage stopped exit 127 — the
NDK r27c tree is gone from this VM
(disk cleanup; no download taken,
source-only). This step touches no
native code, so the stages covering
it passed; the native check is owed
once an NDK stands again.
UNVERIFIED-ON-DEVICE.
