# M6, step 70 — a group's roles, read from VR

Landed Dec 7, 2026 — remote `c36a73433330be630066359794f1e498821d40b7` — UNVERIFIED-ON-DEVICE until a real Quest runs it.

## What it is

ROLES on the membership detail opens that group's role list.
A row opens the role — its name, its title, the description
wrapped to two lines, and how many members hold it. Roles
are a read this step: the detail carries no assignment
button, and the member detail's TITLE is the role title the
grid gave that member (steps 66/67) — this view is where the
wearer reads what the roles themselves are.

## The wire

`GroupRoleDataRequest` (Low 371) + `GroupRoleDataReply`
(Low 372), ported field-for-field from linkpoint-base into the
vendored trunk (`Wire.kt` + `Messages.kt` + the `GroupRole`
model in `Models.kt` — the android trunk carries neither id
nor the model, so docs/SEAM.md records the divergence; new
blob SHAs `4231f645…` / `9a1c5bf7…` / `aa5dea76…`).

- The numbers follow `SetGroupAcceptNotices` (370) in the
  template's group run: 366/367 members, 368 activate, 370
  accept-notices, 371/372 role data, 375/376 titles.
- Lumiya's `SLMessageFactory` sparse-switch keys prove
  them: `-0xfe8d -> GroupRoleDataRequest`, `-0xfe8c ->
  GroupRoleDataReply`, calibrated against
  `GroupProfileRequest -0xfea1 = 351` (the step-54
  calibration: the key is the number minus 65536).
- The SL wiki's `GroupRoleDataRequest` layout (AgentData +
  GroupData / GroupID + RequestData / RequestID) matches
  the base's builder field-for-field: AgentData (agent +
  session ids), the group id, a fresh request id (64-byte
  body).
- The reply decodes as AgentID, GroupID, RequestID, the
  grid's role count (s32), then one RoleData block per role
  (u8 count, at most 255): RoleID, Name, Title,
  Description (str1 each), Powers (u64), Members (u32).
  Lumiya's `GroupRoleDataReply$RoleData` fields read the
  same six, in the same order.

## The model

`VrGroupRoles.kt` — `VrGroupRoles` + `GroupRoleRow`, the
member store's shape per group:

- Each reply replaces that group's list outright (the
  base's `applyRoles` rule), with the grid's total count
  beside it — a partial list (more than 255 roles) reads
  as "ROLES (12 OF 300)", never as the whole group.
- Rows sort by name, case-insensitive, then by id; a role
  is always found by id, never by name.
- `roleDescriptionLines` wraps the description to two
  lines (`wrapDialogMessage`, the dialog view's wrapper)
  with "..." on the cut, blank reading as nothing — the
  profile view's `profileAboutLines` idiom at two lines
  instead of four.
- The powers bitmask rides the model (the base's field,
  field-for-field) but the view does not render it: the
  60-odd named powers are a mapping chunk of their own,
  and a raw hex is not a permission the wearer can read.

## The send

`RegionConnect.requestGroupRoles(groupId)` — a reliable
`GroupRoleDataRequest` carrying the group id + a fresh
request id; false, sending nothing, when not CONNECTED or
with no circuit. There is no capability path for roles —
the UDP request is the only path. `onGroupRoles` delivers
the reply to the activity: the roles replace that group's
list wholesale. No name lookup rides the listener — a
role's name comes on the wire, never from
GetDisplayNames.

## The view

The membership detail's band between the notices toggle
and the composer row is halved now (the step-49
halved-row idiom, the step-69 composer halving): MEMBERS
on the left half, ROLES on the right. The roles view
itself reuses the IM thread list's layout (nine rows a
page, PREV / BACK / NEXT in the footer) with its own
detail layout — NAME, TITLE, DESCRIPTION (two wrapped
lines), MEMBERS — and BACK on the form's button rect.
The activity asks for the list once per view-open for a
group with no list (the `rolesListsRequested` dedup, the
group-profile discipline), and the view reads the live
store each frame, so a reply landing while it is open
fills the list the same frame. A detail whose role left
the store under it falls back to the list; a view whose
group left the membership falls back to the membership
list. A leave confirmed for the group closes the view
with the detail; a fresh login clears the store with the
view.

## What it is not

- No role assignment: putting members in roles
  (GroupRoleChanges, Low 342) is a later chunk — this
  step only reads the list.
- No named powers: the detail does not render the
  bitmask; mapping the powers to their names is its own
  chunk.
- No Layer 2: other residents learn of nothing here —
  the roles are the grid's own record, read, not sent.

## Verification

ProbeHarness section 124 (19 checks, harness 1926 total):
the 371/372 numbers following 370; the builder's 64-byte
body (agent + session + group + fresh request id);
the reply decode (two roles, the grid's count, powers and
member counts); the store (wholesale per group, sort by
name then id, the no-list reads, `withoutGroup` with its
no-op identity); the row line (name + title + count);
the description wrap (two-line cap, "..." cut, blank to
nothing); the title (whole / partial / paged); the
paging (nine rows, clamped stale page); the connect send
(reliable, true; before connect false, sending nothing);
the reply delivery and the silent drop with no listener;
the layouts (list rows + footer, detail BACK only); the
renders (LOADING / NO ROLES YET / rows; the detail's five
lines with the wrapped description; ROLES teal on the
right half beside MEMBERS on the left, the gap between
them reading as no fill). The three section-109/120
checks that probed the old full-width MEMBERS band moved
to the left half's centre (0.2656) and corner (56, 264),
with ROLES probed on the right (0.7344 / 536, 264) and
the gap (0.5) reading as no hit.

Still owed: first run on a Quest.
