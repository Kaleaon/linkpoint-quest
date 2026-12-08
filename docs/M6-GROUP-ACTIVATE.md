# M6, step 56 — activate a group from VR (Dec 7, 2026)

Remote: 373645f6d3b563f45a6dcf2861a9f436c952f9d5 (tree 990a3c0ee3a950b67a94b3ee86649738ff414d4a, parent 9b36dde51f03956aa498ca067fdd4f83f095b7a2).

The group tag, from VR at last: the membership detail's
composer row gains ACTIVATE beside LEAVE, so any group
the wearer is in — session or not — can become their
active group, and a tap on the tag clears it. The step is
the named follow-up the step-55 doc owed: activating a
group was a separate step, not the membership list. Still
UNVERIFIED-ON-DEVICE: first run on a Quest.

## The wire

`ActivateGroup`, Low 368, is the trunk builder the step
inherits: `Messages.activateGroup(agentId, sessionId,
groupId)` builds a reliable message carrying the group id
inside AgentData — AgentData (agent + session) + the
group id, 48 bytes, zerocoded — field-for-field with
linkpoint-base's `Messages.activateGroup`, so no SEAM
entry is owed. The base's `ViewerSession.activateGroup`
sends exactly this, and the shell's `RegionConnect
.activateGroup` mirrors its shape: false — and nothing
sent — when not CONNECTED or with no circuit.

Deactivation is the same message carrying the zero UUID.
That is not a guess from the template: Lumiya's
`GroupMainProfileTab` deactivates with
`ActivateGroup(UUIDPool.ZeroUUID)` — activate with the
group id, deactivate with zero — and the base sends
whatever id it is given, so the zero id is the wire's
own off switch. The shell records the tag when the send
succeeds and clears it when the zero send succeeds; a
failed send changes nothing, because the grid still
holds the old tag.

There is no reply. The grid never confirms an
activation — no `ActivateGroupReply` exists in the
template, the base waits for nothing, and Lumiya keeps
its own `activeGroupID` locally — so the shell's record
is the last activation this login sent (the step-38
delete rule: the local record follows the send, not a
reply). The shell never claims the grid agreed, and a
fresh login clears the record: the grid's own active
group is not in AgentGroupDataUpdate, so nothing here
replays the old tag.

## The model

`VrGroupActivate.kt` (pure Kotlin, no Android imports)
is the record: `GroupActivate` holds the active group id
(or null for no tag) as one immutable value, so the loop
thread holds it in one var and one write swaps the whole
record — no torn reads. `withActivated` sets the tag,
`deactivated` clears it, `clear` empties it outright, and
`activateLabel` reads "ACTIVE" for the tag and "ACTIVATE"
for any other group. The zero UUID is the top-level
`GROUP_ACTIVATE_ZERO_UUID` — `UUID(0, 0)` — so the
activity's deactivate send and the harness's wire check
read the same value, never two spellings of zero.

The record is by id, never by name: two groups sharing
a display name are distinct tags, and a name resolving
between taps never activates the wrong one. A leave
confirmed by LeaveGroupReply drops the tag with the
membership — the activity clears the mark when the left
group was the tag — so a left group is never still the
tag, and the membership list dropping a group under the
view can never strand the record on a group that is not
there.

## The view

The membership detail (`VrGroupMembershipPanel.kt`) is
the tag's home: the composer row splits into halves, the
offer detail's answer-row shape — ACTIVATE on the left,
LEAVE on the right — with BACK centred under them, the
same rects the offer detail draws. The detail gains a
fourth line, "ACTIVE: YES" / "ACTIVE: NO", under NAME /
ID / SESSION, so the wearer reads the tag without
tapping; the list rows gain " (ACTIVE)" after " (CHAT)",
so the tag shows in the list too.

ACTIVATE draws teal, lit while its group is the tag —
its label reading ACTIVE then — and a tap on the tag
clears it instead of re-sending the same activation.
The tap is a toggle, not an arm: activation is not
destructive, so no two-tap confirm is owed (unlike
LEAVE beside it, which keeps its arm). A tap while the
leave arm is live for the same group leaves the arm
alone: the two buttons are independent, and BACK still
clears only the leave arm's pending mark. The status
names the result on the membership view — "ACTIVE
<name>", "GROUP TAG OFF", "NOT CONNECTED" red on a send
with nowhere to go — and the pixels provider reads the
record each frame, so a tag set while the view is open
lights its button at once.

## What is NOT here

The group session view carries no ACTIVATE button: the
membership detail is the tag's home, and the session
view's top-right rect is LEAVE's. The group title (which
role's title shows in the group — `GroupTitleUpdate`,
Low 377) landed as M6 step 134
(docs/M6-GROUP-TITLE.md): the tag is the group, the
title is which of its roles speaks for you. Group
notices (whether a group's notices reach the
wearer — `SetGroupAcceptNotices`, Low 370) are separate
too. The active group is not shown on the nameplate
yet — the flat status line half landed as M6 step 136
(docs/M6-ACTIVE-GROUP-STATUS.md): the membership view
names it, and the wearer's own nameplate is a later
chunk.

## Verification

ProbeHarness section 110 (4 checks, harness 1752
total): the tag record (activate by id, label ACTIVE /
ACTIVATE, deactivate and clear empty it, the zero UUID
is UUID(0, 0)); the wire (`ActivateGroup` Low 368,
reliable, 48 bytes — agent + session + group — and the
zero-UUID body carrying zeros); the detail render
(ACTIVATE teal on the left half, lit while the tag,
LEAVE still teal on the right half, the ACTIVE line
present); the list render (the tag's row gains
" (ACTIVE)"). Section 109's detail checks were updated
for the split composer row: the hit test now pins
ACTIVATE at 0.2617 and LEAVE at 0.7382 (the old centred
point 0.5 is the gap between them), and the LEAVE teal
pixel moved from (400, 324) to (700, 324).

`hidden_files/verify.sh`: `VrGroupActivate.kt` added to
the PURE list.
