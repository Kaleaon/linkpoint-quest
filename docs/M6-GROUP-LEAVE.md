# M6, step 54 — leave a group from VR (Dec 6, 2026)

Remote: 4351161591efacd3e19a145c33ae0e7ad560dc99 (tree 33e9727b2783356002dbab46b5f71fa7906518a5, parent ee2f37e6b2a06071eb1ca2292e168cd0172faba6).

LEAVE on the group session view: two taps to end the
membership — first tap arms it for that session's group,
second tap sends — and the session drops only when the
grid's `LeaveGroupReply` answers success. The button
lives on the session view's top-right rect (the IMS
button's rect, free there — the session view hides IMS),
mirroring PROFILE on the IM thread view. Still
UNVERIFIED-ON-DEVICE: first run on a Quest.

## The find: the trunk's LeaveGroup numbers were wrong

The vendored trunk carried `LeaveGroupRequest = low(393)`
and `LeaveGroupReply = low(394)`. The template leaves
393/394 unassigned, and three independent sources prove
the numbers are Low 347 / Low 348:

- linkpoint-base's group block runs 340–352, consecutive:
  CreateGroupReply 340, UpdateGroupInfo 341,
  GroupRoleChanges 342, JoinGroupRequest 343,
  JoinGroupReply 344, EjectGroupMemberRequest 345,
  EjectGroupMemberReply 346, **LeaveGroupRequest 347,
  LeaveGroupReply 348**, InviteGroupRequest 349,
  InviteGroupResponse 350, GroupProfileRequest 351,
  GroupProfileReply 352. The trunk's own
  GroupProfileRequest = 351 sits inside that same run —
  the trunk's 393/394 contradicts its own anchor.
- Lumiya's `SLMessageFactory` sparse-switch keys (the key
  is the message number minus 65536, read from the
  decompiled `lumiya-apktool/smali/.../SLMessageFactory
  .smali` switch table): LeaveGroupRequest -0xfea5 →
  347, LeaveGroupReply -0xfea4 → 348 — calibrated
  against EjectGroupMemberReply -0xfea6 → 346,
  InviteGroupRequest -0xfea3 → 349,
  GroupProfileRequest -0xfea1 → 351,
  GroupProfileReply -0xfea0 → 352, ActivateGroup -0xfe90
  → 368, AgentGroupDataUpdate -0xfe7b → 389, every one
  matching linkpoint-base.
- The Second Life wiki's LeaveGroupRequest layout
  (AgentData + GroupData/GroupID) matches the builder body
  the trunk already carried — the body and the reply
  decode were field-for-field right all along; only the
  numbers were wrong, so a leave built on them would have
  gone out on a number the grid never answers.

The correction is a SEAM divergence, not a re-vendor:
`Wire.kt` now carries `LeaveGroupRequest = low(347)` and
`LeaveGroupReply = low(348)` (new blob `8dc4b32f…`,
docs/SEAM.md records the move from `5a5bb984…`), and the
harness pins the corrected numbers (section 108). The
trunk's builder and decode are untouched otherwise.

## The wire

- `LeaveGroupRequest` (Low 347): reliable, AgentData
  (agent id, session id) + GroupData (GroupID) — a
  48-byte body, the base's `ViewerSession.leaveGroup`
  sends exactly this. The grid answers with
  LeaveGroupReply.
- `LeaveGroupReply` (Low 348): AgentID + GroupID + a
  success bool — the trunk's decode, already vendored.
  Success true means the membership ended; success false
  means the grid refused — a sole owner cannot leave, per
  the wiki — and the session stays.

## The model

`VrGroupLeave.kt` (pure Kotlin, no Android imports) is
the `FriendRemove` arm's shape for a group id:
`GroupLeave` (armed + pendingId) + `GroupLeaveTap`
(NotArmed / FirstTap / Confirm) — toggleArmed /
disarm / clearPending / tap. The confirm is by group id,
never by name: two groups sharing a display name are
distinct leaves, and a name resolving between the two
taps never leaves the wrong one. One immutable value, so
one volatile swap carries the whole arm.

`VrGroupLog` (`VrGroupSession.kt`) gains the drop the
leave needs: `withoutSession` (one session by its wire
session id, the latest re-pointing to the newest-created
remaining session), `sessionForGroup` (the session
addressed to a group id — sessions are keyed by session
id, the group id is the address, and the two are never
assumed equal), and `withoutGroup` (every session of one
group — leaving a group ends all its conversations, not
just the open one). A drop for an id the log never held
returns the log itself, so a stale or foreign reply can
never invent a drop.

## The send and the reply

`RegionConnect.leaveGroup` (reliable LeaveGroupRequest,
false when not CONNECTED or with no circuit) and the
`onLeaveGroupReply` listener, wired in the activity like
`onFriendshipTerminated`. The send-first rule here is
confirm-by-reply, not drop-on-send: the protocol sends a
confirmation, and a refused leave must not silently lose
the session — the base drops at once and ignores the
reply, the shell waits for it. The activity's
`leaveGroup` helper: a failed send says "NOT CONNECTED"
and keeps the arm latched for a retry; a successful send
disarms the arm, marks the leave in flight
(`leavingGroupId`), and says "LEAVING <name>". The reply
listener, for the group with a leave in flight only:

- success: the log drops every session of the group
  (`withoutGroup`), the view falls back to the session
  list when the open session was the one left, the
  notice reads "Left <name>" on the flat status line
  (standing until a fresh login clears it), and the
  view's status reads "LEFT <name>";
- refusal: the view's status reads "CANNOT LEAVE -
  <name>", red, and the session stays — the wearer is
  still in the group.

A reply for a group with no leave in flight is not ours
and changes nothing. A leave in flight dies with the log
on a fresh login, its notice going with the old account.

## The LEAVE tap

The session view's top-right button draws "LEAVE" —
"LEAVE?" lit (the hover fill, like the inventory view's
DELETE / MOVE / COPY / GIVE / RENAME arms) while the arm
is live for this group, "LEAVING" while the grid's answer
is in flight (the tap inert then). LEAVE is the arm and
the tap in one control — unlike the friends list, where
REMOVE arms and a row confirms — so an unarmed tap arms
with this group pending, and a tap while armed for
another group re-targets to this one, never confirming
the other. The chat rasterizer draws it from a new
`leaveLabel` / `leaveArmed` pair on
`renderChatPanelPixels` (the group panel passes them
through `GroupPanelState`), the same way PROFILE rides
the same rect on the IM thread view. BACK from the
session clears the pending mark; closing the group view
disarms outright; a fresh login disarms outright.

## What is NOT here

The group list view has no LEAVE: leaving is from a
session's detail — the group the wearer is talking in.
A group with no session (no lines arrived) cannot be
left from VR yet; the membership list view is the named
follow-up, not invented here. The group profile cache
keeps the left group's name (a re-invite still names it
— true, not a leak); the mute list is untouched
(muting is separate from membership); the group's
pending invitations are untouched (they are for groups
not joined). Activating a group (the group tag,
`ActivateGroup`, Low 368 — the trunk builder already
exists) is a separate step, not this one.

## Verification

ProbeHarness section 108 (10 checks, harness 1739
total): the 347/348 numbers inside the 340–352 block;
the LeaveGroupRequest builder bytes (reliable, 48
bytes, AgentData + GroupID); the LeaveGroupReply decode
(true and false); the GroupLeave arm transitions; the
log drops (`withoutSession` re-pointing the latest,
`withoutGroup` taking every session of the group, absent
ids no-ops); the connect's leaveGroup send and its
before-connect false; the reply delivered to
`onLeaveGroupReply` (success and refusal) and dropped
silently without a listener; the session render drawing
LEAVE teal, lit while armed, and nothing with no label.
