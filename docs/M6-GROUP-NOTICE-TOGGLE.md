# M6, step 64 — group-notice accept toggle from VR (Dec 7, 2026)

Remote: 81d82c63ad34084ddffaee7653127a63d7b3f486 (tree 6848cf55549503c6eac4195e0f35d2bc5d8585fc, parent 8bec2ddc596b422e70d2d7d4b1e719fc8de87ddf).

The older named unlisted piece the step-60 session note
carried — the `SetGroupAcceptNotices` Low 370 toggle —
closes here: the membership detail gains a full-width
NOTICES toggle under its four detail lines, so a group
whose notices the wearer no longer wants goes quiet
without leaving it and without muting it. Muting a
group (step 63) drops its session and its notices from
every surface; this toggle only stops the notices
reaching us — the session keeps speaking, the
membership stays, and the group still lists. Still
UNVERIFIED-ON-DEVICE: first run on a Quest.

## The wire

- `SetGroupAcceptNotices` (Low 370): reliable, AgentData
  + the group id + bool acceptNotices + bool
  listInProfile — the trunk builder ported
  field-for-field from linkpoint-base, so the port is
  the only SEAM divergence (docs/SEAM.md records the
  new blob SHAs). The base's
  `ViewerSession.setGroupAcceptNotices` sends exactly
  this. There is no reply: the grid never confirms the
  flip, so the shell records it when the send succeeds
  and the grid's next AgentGroupDataUpdate confirms it.
- The listing flag rides as true, the grid default.
  The shell holds no per-group listInProfile: the
  AgentGroupDataUpdate block that carries acceptNotices
  carries no listing flag, and the base keeps its copy
  from the AvatarGroupsReply — the groups an avatar
  lists in their profile — which this shell never asks
  for. So a toggle from VR only means to move the
  notices half. A wearer who opted a group out of their
  profile listing on the flat viewer would have it
  re-listed by toggling notices here; carrying the real
  flag waits on the AvatarGroupsReply fetch, a named
  later chunk — the doc says so instead of pretending
  the send is notices-only.

## The model

`MembershipEntry` gains `acceptNotices` (default true —
the grid default for a group whose update never
arrived), carried from `GroupInfo` by
`VrMembership.fromGroupData`, so the membership holds
the grid's word per group. `VrMembership
.withAcceptNotices` flips one group's acceptance: a
group the list never held flips nothing, and a flip to
the value already standing returns the same list, so a
stale tap can never invent a change. The flip is local
at send time, like the tag — the next
AgentGroupDataUpdate rebuilds the value from the
grid's word, so a re-confirmation is a wholesale
rebuild, never a merge.

## The toggle

The membership detail's composer row is quarters-full
(ACTIVATE / NOTICES / PAY / LEAVE), so the toggle
does not join it: it sits full width in the free band
below the four detail lines (y 208..260 — the lines
end at y 160, the composer row starts at y 320), the
teleport view's HISTORY shape. Its label names the
state it stands in — "NOTICES: ON" teal while the
group's notices reach us, "NOTICES: OFF" dim while
they do not — the offer detail's answered-button
idiom, so the wearer reads the flip before tapping
it. One tap flips it: the record follows the send
(the step-38 delete rule), a failed send changes
nothing and the status says "NOT CONNECTED", because
the grid still holds the old acceptance. The toggle
is one tap, not the leave's two-tap arm: the flip is
reversible from this same button, and a tap while the
leave arm is live leaves the arm alone — the two
buttons are independent, like ACTIVATE and NOTICES
before it. The membership view's status names the
flip ("NOTICES ON <name>" / "NOTICES OFF <name>").

The membership clears on a fresh login, and the
acceptance goes with it — a new region is a new
membership list, and the grid's first update
re-states every group's acceptance.

## What this step does not do

- No per-group listInProfile — the send carries true,
  the grid default (see above); the AvatarGroupsReply
  fetch that would carry the real flag is a later chunk.
- No notice filtering on the toggle — a group whose
  notices are off stops receiving them from the grid,
  so there is nothing to filter locally; the step-63
  mute filters are for a mute, which the grid does not
  enforce on the session.
- No toggle on the notices list — its free band holds
  COMPOSE (step 61); the membership detail is where
  the group is managed.
- No toggle for a group with no membership — the
  detail is the only place the toggle lives, and a
  group the wearer is not in has no detail.
- No Layer 2 — a group whose notices are off still
  speaks any pose stream it has; the toggle covers
  notices only.

## Verification

Host-verified by ProbeHarness section 118 (9 checks,
harness 1852 total): the membership model (the
default, the grid's word carried through
fromGroupData, the flip's identity rules, the
re-confirmation rebuild), the builder (reliable Low
370, AgentData + group + both bools, 50 bytes, the
off variant carrying false + true), the send (the
reliable message over a connected RegionConnect, and
nothing before connect), the detail hit test (the
toggle band mapped, the gaps around it missed), the
detail render (teal while on, dim while off, nothing
without a label), and the row carrying acceptance.
Android compile clean apart from pre-existing
warnings in untouched files. Still owed: first run on
a Quest.
