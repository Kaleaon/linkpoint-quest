# M6 step 152 — pick a starting role for a group invite from VR

Dec 9, 2026 (remote 1a09eb13083508cc4c126f8cc7ef0a02f19068ac). The named later chunk from
docs/M6-GROUP-INVITE-SEND.md ("What is NOT here"): the
step-151 invite carried the base's default role (Everyone,
the zero UUID) because the shell had nowhere to pick one.
Now the name resolves first and the wearer picks the role
the invite carries, on the step-72 role picker's shape —
the group's roles, nine a page, a tap sending the invite
with that role's id. The Everyone role rides the
GroupRoleDataReply like any other role, so the picker needs
no synthetic default row: tapping Everyone sends the zero
UUID, the old default. Still UNVERIFIED-ON-DEVICE: first
run on a Quest.

## How the picker works

The invite flow is unchanged until the name resolves —
the INVITE button, the keyboard for the name, the second
tap resolving it from the display-name cache at once or
over a people-directory search, the step-151 shape — and
then, instead of sending at once, the members panel opens
the role picker for the invitee:

1. The name resolves to an id (the cache hit in
   `searchGroupInviteeByName`, or the frame tick applying
   the search reply in `onGroupInviteTick` — both paths now
   open the picker instead of inviting). A resident already
   on the members list refuses with "ALREADY A MEMBER" at
   the open, the step-151 refusal moved earlier — and the
   send still refuses them, because the list can be partial
   past 255 members and the grid's answer is the authority
   for them.
2. The picker is the step-72 picker's shape on the members
   panel (a new mode, INVITE_ROLES): the group's roles,
   nine a page, PREV / BACK / NEXT in the footer, the title
   "ROLES FOR <invitee name>" with the count and the page
   (the step-72 `rolesForTitle`, naming the invitee instead
   of the member). The role list is asked for when the group
   has none (the roles view's dedup — a group with a list
   opens straight onto it, so re-opening never re-asks);
   "LOADING..." while the reply is still on its way, "NO
   ROLES YET" when the reply landed empty, "COULD NOT LOAD"
   when the request never went out.
3. A tap on a role sends the invite with that role's id —
   the step-151 send with a role: a reliable
   InviteGroupRequest (Low 349) carrying the group + the
   one invitee + the picked role, 81 body bytes. The grid
   answers InviteGroupResponse (Low 350) and the frame tick
   names the confirmation only when it matches the invite
   in flight by group + invitee, the step-151 rule. BACK
   abandons the invite with no send; a failed send keeps
   the picker open, so the wearer taps the role again to
   retry instead of retyping the name.

## The model

`VrGroupInviteRole.kt` — the pure-Kotlin model:

- `GroupInviteRolePending` (groupId + inviteeId +
  inviteeName): the invite waiting on its starting role.
  The group rides the pending value, so a reply landing
  after the wearer opened another group's members view can
  never invite into the wrong group — the pixels provider
  and the click dispatch both clear a pending value whose
  group is not this view's group.
- `inviteRoleLine` (the role's own row line, with no "(IN
  ROLE)" mark): nothing is assigned yet, so the step-72
  mark would claim a membership this login never made —
  the tap picks the role the invite carries, it does not
  assign anyone to it.
- `inviteRoleIsDefault` (the zero UUID): the base's
  default invite role, so the picker can name the default
  without inventing a row for it.

## What changed

- `app/src/main/kotlin/app/linkpoint/quest/xr/VrGroupInviteRole.kt`
  (new): the pure-Kotlin model above.
- `app/src/main/kotlin/app/linkpoint/quest/xr/VrGroupMembersPanel.kt`:
  `GroupMembersPanelMode.INVITE_ROLES` + the ROLES render
  branch now serving it too (the title names the invitee,
  the rows read `inviteRoleLine` instead of
  `roleAssignLine`, the footer the same PREV / BACK /
  NEXT).
- `app/src/main/kotlin/app/linkpoint/quest/QuestVrActivity.kt`:
  the invite flow — state vars (`groupInviteRolePending` /
  `groupInviteRolePage`, loop-thread only, like the invite
  arm); `clearGroupInvite` clearing the picker with the
  flow; `openInviteRolePicker` (the "ALREADY A MEMBER"
  refusal at the open, the roles request, "COULD NOT
  LOAD"); `inviteToGroupId` carrying the picked role id
  (default the zero UUID, so the old call shape still
  compiles) and closing the picker on a verdict; the cache
  hit in `searchGroupInviteeByName` and the search reply in
  `onGroupInviteTick` opening the picker instead of
  inviting; the pixels provider's INVITE_ROLES branch (the
  roles read from the live store each frame, a picker for
  another group clearing with the list); the click
  dispatch's INVITE_ROLES branch (rows send with the
  picked role, PREV / NEXT page, BACK abandons with no
  send, INVITE inert — the button draws only on the list).
- `tools/ProbeHarness.kt`: section 206 (7 checks) + the
  three new imports.
- `hidden_files/verify.sh`: the step-152 header note +
  `VrGroupInviteRole.kt` in the PURE list.
- `docs/SCOPE.md`: the step-152 line.

## What is NOT here

- No new wire: the InviteGroupRequest already carried the
  role (the step-151 builder took it as a parameter with
  the zero-UUID default); the trunk is untouched, so no
  SEAM entry is owed.
- No powers gating: the shell does not check whether the
  wearer holds the "Invite People to this Group" power
  before sending — the grid enforces it, silently, the
  step-72 rule for role assignment.
- No sent-invite list or resend — the grid's response is
  the confirmation; a closed view drops a late response,
  never names it (the step-151 rule, unchanged).
- First run on a Quest.

## Verification

Harness section 206 (7 checks, 2815 total): the model (the
pending value carrying group + invitee + name; the row line
plain, never "(IN ROLE)" — pinned against the assign
picker's marked line; the default naming the zero UUID and
nothing else; the title naming the invitee with the count
and the page); the wire (inviteToGroup with a picked role
sends the reliable 81-byte InviteGroupRequest carrying
that role id, field-for-field); the panel (the INVITE_ROLES
render drawing the roles' own lines — byte-identical to
the ROLES render with no assignments, and different from
the render with one assigned; LOADING... / NO ROLES YET /
rows all rendering distinctly).

## Still owed

- First run on a Quest.
- The Asset Blacklist, per-account and persisted, only if Joe
  wants it (step-150 doc).

## Next

Unlisted — a resident invited to a group now joins with
the role the wearer picked, not only Everyone; the next
genuinely workable M6 piece is the next run's call.
