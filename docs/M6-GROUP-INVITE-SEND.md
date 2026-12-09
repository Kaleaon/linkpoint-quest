# M6 step 151 — invite a resident to a group from VR

Dec 8, 2026 (remote a3e896ef71bbb88d4731834c0bbc63cee85b3b78). The outbound half of group invitations — step 51
(docs/M6-GROUP-INVITES.md) landed the inbound half (receive +
answer), step 117 (docs/M6-GROUP-SEARCH.md) landed joining a
group from the directory; inviting a resident to a group we are
in was the remaining half. The members list now has an INVITE
button, full width in the free band between the rows and the
footer — first tap latches the arm and opens the VR keyboard
for the name, DONE returns with the draft standing, second tap
resolves the name and sends the invite. Still
UNVERIFIED-ON-DEVICE: first run on a Quest.

## How the invite works

The invite rides the step-104 friend-add shape exactly — the
name resolves the same way, the search is the same search, and
the send is the same discipline (never claimed before the grid
confirms):

1. The name is typed on the VR keyboard (GROUP_INVITE_NAME,
   capped at the longest legacy full name, 63 — the step-104
   cap, shared helper `friendAddNameValid`, so the two drafts
   can never disagree about what a name is). A blank draft
   refuses with "TYPE A NAME" and stays armed, so the wearer
   types a name instead of inviting nobody.
2. The name resolves from the display-name cache first
   (`friendAddCachedId` — one id carrying the typed name,
   case-insensitive, no search) — otherwise the people-directory
   search goes out (a reliable DirFindQuery, Low 31, flags
   PEOPLE = 1, the step-104 search) and the reply lands on the
   `onPeopleSearchResults` listener, which matches the query id
   and stashes `GroupInviteReply` for the frame tick to invite —
   with the group riding in the reply, so a reply landing after
   the wearer opened another group's members view can never
   invite into the wrong group. A search that outlives its
   fifteen seconds (the base's `searchPeople` timeout) ages out
   with "NO ANSWER" and the pending search clears, so the wearer
   retries.
3. The invite goes out as a reliable InviteGroupRequest (Low 349)
   carrying the group id and one invite — 81 body bytes
   (AgentData 32 + GroupID 16 + count 1 + invitee 16 + role 16)
   — with the base's default role (Everyone, the zero UUID).
   The grid answers InviteGroupResponse (Low 350) — agent,
   invitee, group, role, the joining fee (s32), the member
   limit (s32) — and the frame tick names the confirmation
   only when it matches the invite in flight by group +
   invitee: "INVITE SENT", or "INVITE SENT - FEE L$ <fee>"
   when the group charges a joining fee (paid by the invitee
   on accepting, never by us).

## The trunk port: InviteGroupRequest + InviteGroupResponse

The vendored trunk carried neither id — the invite is a new
port, not a correction. Proven three ways before any code was
written:

1. linkpoint-base `Wire.kt`: InviteGroupRequest = low(349),
   InviteGroupResponse = low(350), inside the template's own
   group block (340–352, the step-54 LeaveGroup proof:
   CreateGroupReply 340 … GroupProfileReply 352 — and the
   step-54 Lumiya calibration, `-0xfea3 = 349`, lands on the
   same number).
2. linkpoint-base `Messages.kt`: `inviteGroupRequest` =
   `agentData(agentId, sessionId).uuid(groupId).u8(count)` +
   per invitee `uuid(invitee).uuid(role)` — the 81-byte body
   this step sends — and the InviteGroupResponse decode
   (agent, invitee, group, role, fee s32, limit s32 →
   `Incoming.GroupInviteResponse`).
3. linkpoint-base `ViewerSession.kt`:
   `inviteToGroup(groupId, inviteeId, roleId = Uuid.ZERO)`
   sends `Messages.inviteGroupRequest` — InviteGroupRequest
   Low 349, InviteGroupResponse Low 350 — and posts the system
   line "Group invitation sent" only on the response, never on
   the send.

The numbers pin the run the same way step 117 pinned the
join: InviteGroupRequest == LeaveGroupRequest + 2,
InviteGroupResponse == LeaveGroupReply + 2. The two blob-SHA
pins (Wire, Messages) were recomputed after the trunk edits.

## Honesty rules

- The invite is never claimed sent before the grid confirms:
  "INVITING \<name\>..." while the response is in flight;
  "INVITE SENT" only on the matching InviteGroupResponse.
- A resident already on the members list refuses with
  "ALREADY A MEMBER" — but the list can be partial past 255
  members, so an unlisted member's invite still goes out and
  the grid's answer is the authority for them.
- A response for another group or another invitee is dropped,
  never named. A reply for a group the view no longer shows is
  dropped, never invited into a group the wearer left.
- A search in flight makes the INVITE tap inert — the wearer
  waits for the grid, never queues a second search behind the
  first. A search that never went out ("NOT CONNECTED") stays
  armed with the draft standing, so the wearer retries.
- Muted residents are NOT refused (step-80 rule): inviting is
  ours to send; their answer completes an invite we sent.
- The invite carries the base's default role (Everyone). A role
  picker is a named later chunk — the step-72 role picker is
  the shape it would reuse.
- The fee is the group's joining fee, paid by the invitee on
  accepting — never by us; the confirmation names it when the
  group charges one.

## Threading

The search, the reply, the sent invite and the response are
@Volatile: the region scope clears the search when the reply
lands and stashes the resolved reply, and stashes the response
when it lands; the loop thread writes the search when it goes
out, sends the invite, and applies the reply + the response
(and ages the search out) on the frame tick, so one write swaps
the whole value — no torn reads. A reply for a search that
already timed out or closed drops by query id; a response for
an invite no longer in flight drops by group + invitee.
Closing the members list (BACK, the chat panel closing, a fresh
login, the group leaving the membership, the group left by a
reply) clears the arm, the draft, the search, the reply, the
sent invite and the response together, so a standing name, a
standing search, or an invite in flight can never fire later by
surprise. An invite already sent is untouched by the clear in
one sense only: its response still lands on the listener, and
the tick drops it for want of a sent invite to match, so nothing
is named for a closed view.

## What changed

- `app/src/main/kotlin/app/linkpoint/quest/xr/VrGroupInviteSend.kt`
  (new): the pure-Kotlin model —
  `GROUP_INVITE_NAME_MAX_LENGTH` 63,
  `GROUP_INVITE_STATUS_SEARCHING` / `NO_ANSWER` /
  `NO_PERSON_ID`, `groupInviteInvitingLine` /
  `groupInviteSentLine`, `GroupInviteSearch` /
  `GroupInviteReply` / `GroupInviteSent`,
  `groupInviteTimedOut` (the friend-add fifteen seconds),
  `groupInviteResponseMatches` (group + invitee; a null sent
  invite matches nothing).
- `app/src/main/kotlin/app/linkpoint/quest/xr/VrGroupMembersPanel.kt`:
  `GroupMembersPanelHit.Invite`;
  `GroupMembersPanelLayout.inviteButton`
  (`PanelRect(0.0469f, 0.6641f, 0.9062f, 0.0859f)` — the
  teleport HISTORY shape, y 340..384 in the free band between
  the rows (end y 300) and the footer (start y 392));
  `hitAt` checks it after the footer buttons, before the rows;
  `GroupMembersPanelState.inviteLit`; the LIST branch draws
  INVITE teal, lit while the flow is live, hover outline;
  MEMBER / ROLES draw no INVITE. NOT the title row: the
  members title runs up to ~29 chars ("MEMBERS (12 OF 300)
  (2/3)") and would collide with a top-left button — the
  friends list title is the bare word "FRIENDS", so its ADD
  geometry does not transfer.
- `app/src/main/kotlin/app/linkpoint/core/net/Wire.kt`:
  InviteGroupRequest = low(349) + InviteGroupResponse =
  low(350), after LeaveGroupReply, with the step-69-style
  comment citing base Wire.kt + the template group block
  340–352 + the step-54 Lumiya calibration. New blob
  `c6dfcd31d75c3fadd7905f2b6e984d67f00e6dab`.
- `app/src/main/kotlin/app/linkpoint/core/net/Messages.kt`:
  `inviteGroupRequest` builder after `joinGroupRequest` (81
  bytes for one invite), `Incoming.GroupInviteResponse` after
  `GroupMemberEjected`, the InviteGroupResponse decode arm
  after the JoinGroupReply arm. New blob
  `1a879cec40a0f482c390113929a2713599d742e5`.
- `app/src/main/kotlin/app/linkpoint/quest/session/RegionConnect.kt`:
  the `onInviteGroupResponse` listener param, the
  GroupInviteResponse dispatch arm, `inviteToGroup(groupId,
  inviteeId, roleId = UUID(0, 0))` — false + sends nothing
  when not CONNECTED / no circuit / the invitee is ourselves
  (the `offerFriendship` self-guard's shape).
- `app/src/main/kotlin/app/linkpoint/quest/xr/LoginFormPixels.kt`:
  `GROUP_INVITE_NAME` — enum entry, label "NAME", the `rect()`
  zero-rect arm + the `formFields` exclusion, so the login form
  never draws it (opened from the members list, never from a
  form tap).
- `app/src/main/kotlin/app/linkpoint/quest/QuestVrActivity.kt`:
  the invite flow — state vars (arm, draft + cursor,
  @Volatile search / reply / sent / response); the
  pixels-provider LIST branch passes `inviteLit` = armed ||
  search != null || sent != null; the members-list dispatch
  Invite branch (inert while a search or invite is in flight;
  first tap latches + opens the keyboard on
  GROUP_INVITE_NAME with "TYPE A NAME"; second tap calls
  `searchGroupInviteeByName()`); BACK clears the flow; the
  group-left fallbacks clear the flow; `clearGroupInvite()`
  in `closeChatPanel`, the fresh-login reset, and the
  leave-reply fallback; the keyboard DONE / edit arms for
  GROUP_INVITE_NAME; the form-click exhaustive `when` arm
  (`GROUP_INVITE_NAME -> {}`); the `onPeopleSearchResults`
  third dispatch branch (query-id match, stash
  `GroupInviteReply` with the group riding it); the
  `onInviteGroupResponse` listener (stash the response);
  `clearGroupInvite()` + `searchGroupInviteeByName()` +
  `inviteToGroupId()` + `clearGroupInviteArmed()` beside the
  friend-add helpers; `onGroupInviteTick()` on the frame tick
  after `onFriendAddTick()` (reply first, then response, then
  timeout); the pixels-provider keyboard snapshot arms (value
  + cursor) for GROUP_INVITE_NAME, so the keyboard shows the
  invite draft instead of the form snapshot's value; the
  roles-picker dispatch's inert Invite arm (the button draws
  only on the list).
- `tools/ProbeHarness.kt`: section 205 (15 checks) + the two
  updated blob pins.
- `docs/SEAM.md`: the Wire + Messages divergence entries.
- `hidden_files/verify.sh`: the step-151 header note +
  `VrGroupInviteSend.kt` in the PURE list.

## What is NOT here

- A role picker — the invite carries the base's default role
  (Everyone). The step-72 role picker is the shape a picker
  would reuse.
- An invite to a group we are not in — the button lives on
  the members list of a group we belong to; with no group
  open there is no invite, and the tap is the fallback's.
- A sent-invite list or a resend — the grid's response is the
  confirmation; a closed view drops a late response, never
  names it.
- First run on a Quest.

## Verification

Harness section 205 (15 checks, 2808 total): the model (the
63-char cap shared with the friend-add cap; the shared
validity rule — blank refused, typed accepted; the timeout
not-due / at-15s / after, null never due; the status lines
SEARCHING... / NO ANSWER / NO PERSON ID; the inviting line;
the sent line plain and with a L$ 250 fee; the response match
— matching, wrong group, wrong invitee, null sent); the wire
(inviteGroupRequest field-for-field — Low 349 + reliable, 81
bytes, AgentData + GroupID + count 1 + invitee + role zero,
nothing left; the number relations InviteGroupRequest ==
LeaveGroupRequest + 2, InviteGroupResponse ==
LeaveGroupReply + 2; InviteGroupResponse decode
field-for-field — agent, invitee, group, role, fee 250,
limit 300); the connect (inviteToGroup sends + true, the
81-byte body field-for-field; false + sends nothing before
connect and for ourselves); the panel (INVITE hit at the
button centre, null in the gaps above and below it, Row(0)
still reading at its probe; the render teal in the free band,
lit while armed; no INVITE on the member detail or the role
picker). The two blob-SHA pins (Wire, Messages) were
recomputed after the trunk edits. Verify: six runs. The first
failed at the harness compile on the missing GROUP_INVITE_NAME
rect() arm in LoginFormPixels (the enum entry was added
without it); re-reading found the formFields exclusion and
the keyboard snapshot value/cursor arms missing too — all
three added. The second passed all 15 section-205 checks but
failed two pre-existing section-120 checks test-side — their
LIST control renders probed (100/400, 346), now inside the
INVITE button's band; the list-control probes moved to y 330.
The third was killed by a runtime restart mid-harness-compile
(no result). The fourth passed all 2808 harness checks except
one flake — "connect falls back to GetMesh when GetMesh2 is
absent" (the 6 s caps-poll budget under load; the sibling
GetMesh2 check and the disconnect check passed in the same
run; nothing in this step touches the caps fetch). The fifth
passed the harness 2808/2808 but failed the android compile on
the roles-picker dispatch's missing Invite arm (the harness
compiles only the pure sources, so it never sees the
activity) — the inert arm added. The sixth: "M2 verify OK",
2808 harness checks, 0 failures. Full stream:
hidden_files/verify-2026-12-08-m6-group-invite-send.log.

## Still owed

- First run on a Quest.
- A role picker for the invite (the step-72 picker is the shape).
- The Asset Blacklist, per-account and persisted, only if Joe
  wants it (step-150 doc).

## Next

Unlisted — a resident can now be invited to a group from VR;
the next genuinely workable M6 piece is the next run's call.
