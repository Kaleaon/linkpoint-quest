# M6, step 65 — the real profile-listing flag on the notices toggle from VR (Dec 7, 2026)

Remote: 63937939ce57d96825eb9752d25bf9e2edabfdd6 (tree 61a31ad765dd788f75660a0f48aedaca08d0dca4, parent ec834c7718f2f56dae63b6c4ff099742703b6352).

The step-64 toggle sent the profile-listing flag as a
hardcoded true, the grid default, because the shell held
no per-group `listInProfile` — so a wearer who opted a
group out of their profile listing on the flat viewer
would have it re-listed by toggling notices in VR. This
step carries the real flag, per group, so the toggle
sends what the grid last said. Still
UNVERIFIED-ON-DEVICE: first run on a Quest.

## Where the flag lives

The UDP AgentGroupDataUpdate (Low 389) the membership
list rides on carries no listing flag at all — the
wiki's layout is GroupID, GroupPowers, AcceptNotices,
GroupInsigniaID, Contribution, GroupName, nothing else
— and the trunk's decode reads exactly that. The flag
lives only in the caps form of the same event, which
the shell already polls over the event queue for
TeleportFinish: the event body carries `GroupData` (one
map per group) and a parallel `NewGroupData` list — one
map per group, in the same order, carrying only
`ListInProfile`.

The shape is linkpoint-base's
(`groupInfosFromEvent`, linkpoint-base
`ViewerSession.onEvent`): the flag for a group is the
`NewGroupData` entry at the group's own index.
Lumiya's caps `AgentGroupDataInfo` agrees — its
`GroupData` entries and its parallel `NewGroupData`
entries both carry `ListInProfile`. The base reads the
parallel block; this step does the same, never
re-derived.

## The correction to the step-64 doc

The step-64 doc named "the AvatarGroupsReply fetch"
as the later chunk that would carry the flag. That
naming was imprecise, and this step corrects it
instead of building the wrong fetch: the base's
AvatarGroupsReply decode yields one reply-wide bool,
not a flag per group — its own test builds the body
with a single trailing bool — so no reply fetch could
have carried the flag per group. The caps event the
shell already polls does, per group, and no new
request is needed: the dataserver sends the event
whenever the membership set changes, and the event
queue delivers it.

## The model

`MembershipEntry` gains `listInProfile: Boolean?`
(null while the caps event never carried it — "no
listing info" is not "unlisted", and the toggle then
sends true, the grid default, exactly as step 64
did). `VrMembership.withListInProfile` merges a
`groupListingFromEvent` map into the membership:
only the groups the membership already holds gain or
refresh a flag, so a flag for a group the wearer is
not in can never invent a membership, and a group
the event does not name keeps the flag it had; an
empty map returns the same list, so an OpenSim event
(no `NewGroupData` at all) changes nothing. The
parallel read is by index, the base's rule: a
`GroupData` entry without a usable `GroupID` still
consumes its `NewGroupData` slot, so the groups after
it still line up; a `NewGroupData` entry past the end
of `GroupData`, and a non-boolean `ListInProfile`,
contribute nothing; a later entry for the same group
id wins, like the membership's later-update rule.

## The rebuild rule

The UDP form carries no flag, so a wholesale
rebuild of the membership must not drop the one the
caps event already gave us: `VrMembership
.fromGroupData` gains a `previous` parameter, and
each group's flag carries forward from the list being
replaced — the base's rule for its own UDP feed
("keep the value the caps feed gave us", in the
`AgentGroupsData` dispatch arm). A group the
previous list never held starts unknown, and a group
the new list drops loses its flag with its
membership. The activity passes its current
membership as `previous` in the `onAgentGroupData`
handler.

## The wire

No new wire: the same reliable SetGroupAcceptNotices
(Low 370) as step 64, only the listing flag changes.
`RegionConnect.setGroupAcceptNotices` gains the flag
as a parameter (defaulting to true, so the step-64
call shape still compiles and still sends the grid
default), and the activity's `toggleGroupNotices`
passes the entry's flag, or true while it is unknown.
The `onSimEvent` arm for `AgentGroupDataUpdate` sits
beside TeleportFinish in the same function, over the
same queue: the event is parsed, and a non-empty
listing reaches the new `onGroupListing` listener,
which merges it into the membership on the UI thread.
An event with no listing information never reaches
the listener — the listener never has to tell "no
info" from "unlisted". The flag arrives only once
the region's event queue runs (a region with no
`EventQueueGet` capability has no caps events at
all); until then the toggle keeps sending true, the
grid default, which is safe — a toggle can only
re-list a group the wearer had opted out on a region
whose queue never delivered the flag, and the next
event corrects the record.

## What this step does not do

- No AvatarGroupsReply fetch — the correction above
  says why: the reply carries no per-group flag.
- No change to the toggle's look or behaviour — the
  button still reads "NOTICES: ON" / "NOTICES: OFF"
  and still flips the acceptance in one tap; only
  the flag riding with the send changes.
- No listing flag on the membership view — the flag
  is a send parameter, not a row the wearer reads;
  the detail shows no new line.
- No Layer 2 — a group whose notices are off still
  speaks any pose stream it has; the toggle covers
  notices only.
- No `listInProfile` from the `GroupData` entries'
  own field — Lumiya's caps class shows the flag
  there too, but the base reads the parallel block
  and this step follows the base; if the flag never
  arrives on some grid the behaviour degrades to
  step 64 (true), never to a wrong false.

## Verification

Host-verified by ProbeHarness section 119 (10
checks, harness 1862 total): the event parse (the
parallel block by index, the OpenSim empty map, a
`NewGroupData` entry past the end, a non-boolean
flag, a missing id consuming its slot, a later
duplicate winning), the merge (only into members,
the unnamed keeping theirs, the unknown dropped,
an empty map returning the same list), the rebuild
carry-forward (and unknown without a previous
list), the send (the reliable Low 370 carrying the
stored false), and the entry defaulting to unknown.
Android compile clean apart from pre-existing
warnings in untouched files. Still owed: first run
on a Quest.
