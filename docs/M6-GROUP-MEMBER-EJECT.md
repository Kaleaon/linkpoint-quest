# M6, step 69 — eject a group member from VR

Landed Dec 7, 2026 — remote `0d008db56eaf72883caa037ba121c0933e31f5a3` — UNVERIFIED-ON-DEVICE until a real Quest runs it.

## What it is

EJECT on the member detail view ejects that member from the group.
Two taps, the step-54 leave arm's shape per member: the first tap
arms the eject for this member ("EJECT?", lit), the second sends
it. The member drops from the list only when the grid's
`EjectGroupMemberReply` (Low 346) answers success — the step-54
confirm-by-reply rule. A refused eject (the wearer lacks the
eject power, or the member owns the group, per the SL wiki) names
itself on the view's status line and the member stays.

## The wire

`EjectGroupMemberRequest` (Low 345) + `EjectGroupMemberReply`
(Low 346), ported field-for-field from linkpoint-base into the
vendored trunk (`Wire.kt` + `Messages.kt` — the android trunk
carries neither id, so docs/SEAM.md records the divergence; new
blob SHAs `32254f1e…` / `b2428a2b…`).

- The numbers sit in the template's own group block (340–352,
  the step-54 LeaveGroup proof: CreateGroupReply 340 …
  GroupProfileReply 352).
- The SL wiki's `EjectGroupMemberRequest` layout (AgentData +
  GroupData / GroupID + EjectData / EjecteeID, variable) matches
  the base's builder field-for-field: AgentData (agent + session
  ids), the group id, a u8 count, then one uuid per ejectee.
  One ejectee per send here (65-byte body); the builder carries
  1..255, like the base.
- The reply decodes as AgentID, GroupID, success — the reply
  carries no member id, so the caller matches it to the eject in
  flight by group.
- The wiki's rules, honoured: the requester must have the power
  to eject, the ejectee must be in the group, and an owner cannot
  be ejected. The grid refuses the last two cases with
  success=false, which the shell answers with "CANNOT EJECT -
  <name>", never by dropping the member.

## The model

`VrGroupMemberEject.kt` — `MemberEject` + `MemberEjectTap`,
the `GroupLeave` arm's shape with the pending key widened to
(group id, member id):

- Disarmed is not an eject tap; the pending member confirms on
  its second tap; any other member becomes the pending one.
- EJECT again disarms; BACK clears only the pending mark;
  closing the view or a fresh login disarms outright.
- The confirm is by group id + member id, never by name.

`VrGroupMembers.withoutMember(groupId, memberId)` drops one
member from the store on a successful reply and counts the
grid's total down by one (the reply carries no new count, so
the store counts down the one it holds — the next full reply
re-states it). Absent ids are no-ops returning the same store.

## The send

`RegionConnect.ejectGroupMember(groupId, memberId)` — a reliable
`EjectGroupMemberRequest` carrying the group id + the one
ejectee; false, sending nothing, when not CONNECTED, with no
circuit, or when the member is ourselves. Ejecting ourselves is
leaving's job (the step-47 lure's self-refusal, the same shape —
the connect knows its own agent id, so the guard lives there,
not in the caller). The activity answers a self-refusal with
"CANNOT EJECT YOURSELF" and disarms (retrying would fail the
same way); a not-connected send keeps the arm latched, like the
leave, so the wearer retries from the same member.

`onGroupMemberEjected` delivers the reply to the activity: a
reply for a member with no eject in flight is ignored; success
drops the member, closes the detail back to the list (the detail
has nobody to show), and writes "EJECTED <name>" to the view's
status line and the flat status line's record
(`memberEjectedNotice`); a refusal writes "CANNOT EJECT -
<name>", red, and the member stays.

## The view

The member detail's composer band is halved now (the step-49
halved-composer-row idiom): PROFILE on the left half, EJECT on
the right. The label reads "EJECT" / "EJECT?" (lit while the arm
is live for this member) / "EJECTING" (dimmed while the grid's
answer is in flight — the tap is inert then). The detail still
resolves the open member from the listed join, so a member who
left the store under the view falls back to the list instead of
ejecting a stale id. BACK clears the arm's pending mark; closing
the members view disarms it; a leave confirmed for the group
disarms it with the view; a fresh login clears it with the log.

## What it is not

- No eject from the list — one member at a time, from the
  detail, where the wearer has just read who they are ejecting.
- No role change, no ban list: ejecting is the grid's own
  removal; roles are a later chunk (the base's GroupRoleData
  path, Low 371/372, is not vendored here).
- No Layer 2: other residents learn of the eject through the
  grid's own member-list updates, not through the shell.

## Verification

ProbeHarness section 123 (10 checks, harness 1907 total):
the 345/346 numbers inside the 340–352 block; the builder's
65-byte body (one ejectee) and 81-byte body (two, count 2) plus
the empty-list refusal; the reply decode, success and refusal;
the arm (toggle / first-tap / confirm / re-target across groups
and members / disarm); `withoutMember` (drop + count-down, the
absent-id no-ops); the connect send (reliable, true; before
connect false; self false, sending nothing); the reply delivery
(success + refusal) and the silent drop with no listener; the
render (EJECT teal on the right half, lit while armed, dimmed
while ejecting). Section 121's PROFILE hit-test + hover probes
moved to the left half (0.2656) — the composer band is halved
now, and 0.5 is the gap between the buttons.

Still owed: first run on a Quest.
