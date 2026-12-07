# M6, step 72 — assign roles to a group member from VR

Landed Dec 7, 2026 — remote `2a534ff91e4aed10ed44a46df4ad2ac73a0cfd87` — UNVERIFIED-ON-DEVICE until a real Quest runs it.

## What it is

ROLES on the member detail opens the role picker for that
member. A row is a toggle: tap a role to put the member in
it, tap again to take them out. The member detail's
composer band is thirds now — PROFILE / ROLES / EJECT —
the step-49 halved-row idiom at thirds, like the
membership detail's ACTIVATE / NOTICES / LEAVE row (step
57) and the notice detail's thirds (step 63).

## The wire

`GroupRoleChanges` (Low 342), ported field-for-field from
linkpoint-base into the vendored trunk (`Wire.kt` + the
`GroupRoleChange` model + `Messages.groupRoleChanges` —
the android trunk carries no 342 id and no builder, so
docs/SEAM.md records the divergence; new blob SHAs
`c37e7bf2…` / `b4bd3fd3…`).

- The number sits in the template's own group block
  (340–352, the step-54 LeaveGroup proof: CreateGroupReply
  340 … GroupProfileReply 352), next to
  EjectGroupMemberRequest (345) and LeaveGroupRequest
  (347) the shell already rides; Lumiya's decompiled
  `GroupRoleChanges` carries the same two blocks the
  base's builder writes (AgentData + RoleChange / RoleID +
  MemberID + Change).
- The layout is the base's builder field-for-field:
  AgentData + GroupData / GroupID + a u8 count + one
  RoleChange block per change (RoleID + MemberID + Change
  as a u32 — 0 add, 1 remove, LibreMetaverse's
  `GroupRoleChangeType`), reliable. One change is 85 bytes
  (48 + 1 + 36); the count is a u8, so 1..255 changes per
  message — the shell sends one at a time.
- There is no reply: the grid never confirms a role
  change, and no wire reports which roles a member already
  holds — GroupRoleDataReply carries a count per role,
  never member ids. The record follows the send (the
  step-38 delete rule), like the group tag (step 56).

## The model

`VrGroupRoleAssign.kt` — `VrRoleAssignments`, the record
of the role assignments this login made:

- One value holds both sets — the triples this login
  added and the ones it removed again (the `VrMute`
  shape) — so one volatile swap carries an assignment and
  its toggle together.
- `assignOnTap` is the toggle: add unless this login
  already assigned them (the step-34 gesture idiom — the
  grid sends no gesture-active echo there either, so the
  mark follows this login's own record). A role this login
  removed reads as unassigned, so tapping it again adds it
  back.
- `withAssigned` / `withRemoved` move the triple between
  the sets — the same triple is never in both — and are
  no-ops for the state they already hold.
- `assignedRoleIds` reads one member's roles in one group
  — the picker's "(IN ROLE)" marks.
- The record survives a region crossing and a group leave
  (the mute set's rule, step 35) and clears on a fresh
  login — the assignments belong to the login, not the
  region.

The honest limit, stated on the picker itself by what it
does not show: a member who held a role before this login
shows no mark until this login assigns them; tapping
their row then sends a redundant add, which the grid
accepts. The mark never claims to be the grid's record.
A role's member count on a picker row is the grid's last
count from the role list, never updated by our send: the
grid re-states the counts on the next role reply, and the
shell invents none.

## The send

`RegionConnect.assignGroupRole(groupId, roleId, memberId,
add)` — a reliable `GroupRoleChanges` carrying the group
id + the one change; false, sending nothing, when not
CONNECTED or with no circuit. Assigning ourselves is
allowed — a wearer may hold a role in their own group —
so there is no self-refusal here, unlike the eject; the
grid refuses the send when the wearer lacks the power,
silently, since no reply exists to carry the refusal.

## The view

The member detail's composer band is thirds now:
PROFILE on the left third, ROLES in the middle, EJECT on
the right (the step-67/69/121/123 probes moved to the new
centres — PROFILE 0.1875, ROLES 0.5, EJECT 0.8125 — and
the eject render probe moved from x 560 to x 720, since
the old probe now reads the ROLES button). ROLES opens
the picker for the open member: the group's roles, nine
a page, with " (IN ROLE)" on the roles this login
assigned — "LOADING..." while the reply is still on its
way, "NO ROLES YET" when the reply landed empty — with
PREV / BACK / NEXT in the footer, the list layout's
shape. The title names the member — "ROLES FOR PYN (3)"
— with the count and the page, so a partial list never
reads as the whole group. The activity asks for the role
list when the picker opens for a group with none (the
roles view's dedup, `requestGroupRolesFor` — a group with
a list opens straight onto it, so re-opening never
re-asks); a send with nowhere to go says "COULD NOT
LOAD" on the picker's status line, so opening the picker
again retries it. A row tap toggles through
`assignGroupRole` and the status names the result —
"ADDED PYN TO OFFICERS" / "REMOVED PYN FROM OFFICERS" —
or "NOT CONNECTED" on a failed send. BACK returns to the
member detail; a member who left the store under the
picker falls back to the member list, never a dead view; a
leave confirmed for the group closes the picker with the
members view; a fresh login clears the record with the
view.

## What it is not

- No read of a member's current roles: no wire reports
  them, so the picker can only show this login's
  assignments — a pre-existing membership stays
  invisible until this login assigns it.
- No role creation / deletion / rename: this step only
  moves members in and out of roles the grid already has.
- No powers gating: the shell does not check whether the
  wearer holds the "Assign Members to Assigner's Roles"
  power before sending — the grid enforces it, silently.
- No Layer 2: other residents learn of nothing here —
  the change is the grid's own record, sent, not streamed.

## Verification

ProbeHarness section 126 (15 checks, harness 1957 total):
the 342 number inside the template's 340–352 group
block; the change codes (0 add, 1 remove); the builder's
85-byte single-change body and 121-byte two-change body
read back field-for-field (agent, session, group, count,
role, member, code); the 1..255 require; the record (add
→ toggle to remove → add back, the no-op identities, the
sets kept apart by group and member, `assignedRoleIds`
per member, the fresh-login clear); the row line (" (IN
ROLE)" only where this login assigned); the title
("ROLES FOR PYN", whole / partial / paged); the connect
send (reliable, true; add carrying code 0, remove code 1;
before connect false, sending nothing); the layouts (the
composer band's thirds, exact rects, the gaps reading as
no hit); the renders (LOADING / NO ROLES YET / rows with
the mark; ROLES teal in the middle third; the footer
paging). The section-121 hit-test check and the
section-123 eject render check moved to the new thirds
(the old halved probes at 0.2656 / 0.7344 and the x-560
probe now read the ROLES button). The two feed blob-sha
checks moved with the trunk port (Wire `c37e7bf2…`,
Messages `b4bd3fd3…`).

Still owed: first run on a Quest.
