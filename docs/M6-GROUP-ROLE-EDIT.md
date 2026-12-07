# M6, step 73 — rename + delete group roles from VR

Landed Dec 7, 2026 — remote `9f60239bd36d1f39bf97d37791e628a126e00350` — UNVERIFIED-ON-DEVICE until a real Quest runs it.

## What it is

The role detail gains a RENAME / DELETE halved row in the
free band between the details and POWERS. RENAME opens the
VR keyboard prefilled with the role's name; DONE leaves the
draft standing, and a second RENAME tap applies it. DELETE
is a two-tap arm — first tap arms it ("DELETE?"), second
tap sends the delete.

## The wire

`GroupRoleUpdate` (Low 378), ported field-for-field from
linkpoint-base into the vendored trunk (`Wire.kt` + the
`GroupRoleUpdate` model + `Messages.groupRoleUpdate` —
the android trunk carries no 378 id and no builder, so
docs/SEAM.md records the divergence; new blob SHAs
`f5b3539e…` / `13fbe621…`).

The number is proven three ways, all recorded in the
code's docstrings:

- The message template's own `GroupRoleUpdate` entry
  (Low 378): AgentData (AgentID, SessionID, GroupID) +
  RoleData Variable (RoleID, Name Var 1, Description Var
  1, Title Var 1, Powers U64, UpdateType U8). The SL wiki
  confirms the layout and that UpdateType is
  `LLRoleChangeType`; invalid values are ignored by the
  grid.
- The SL viewer's `roles_constants.h`:
  `LLRoleChangeType` 0 RC_UPDATE_NONE, 1 RC_UPDATE_DATA,
  2 RC_UPDATE_POWERS, 3 RC_UPDATE_ALL, 4 RC_CREATE,
  5 RC_DELETE. `llgroupmgr.cpp`: `sendRoleChanges` packs
  one RoleData block per pending change; `setRoleData`
  computes data+powers → RC_UPDATE_ALL, data-only →
  RC_UPDATE_DATA, powers-only → RC_UPDATE_POWERS;
  `deleteRole` sets RC_DELETE with an empty
  `LLRoleData`; `LLGroupRoleData::getMembersInRole` —
  "if (mRoleID.isNull()) { // This is the everyone
  role" — the Everyone role's id is the zero UUID.
- Lumiya's decompiled `GroupRoleUpdate` + `SLGroupManager`:
  pack order RoleID, Name, Description, Title, Powers,
  UpdateType; factory case `-65158` (= 378);
  `SetRoleProperties` sends 3 for an existing role, 4
  for a new one with a fresh random UUID; `DeleteRole`
  sends 5 with empty strings and zero powers.

The layout is the template's field-for-field: AgentData
+ GroupData / GroupID + a u8 count + one RoleData block
per update (RoleID + Name str1 + Description str1 +
Title str1 + Powers u64 + UpdateType u8), reliable. A
rename of "Officers" is 88 bytes (48 + 1 + 39); a delete
is 80 bytes (48 + 1 + 31); two updates in one message
are 119 bytes. The count is a u8, so 1..255 updates per
message — the shell sends one at a time.

A rename sends RC_UPDATE_ALL (3) carrying the role's
whole record beside the new name — the viewer sends the
whole record, never a name alone. A delete sends
RC_DELETE (5) with empty strings and zero powers. There
is no reply, so the local record follows the send (the
step-38 delete rule), like the group tag (step 56); the
grid's next role reply re-states the list wholesale.

## The model

`VrGroupRoleEdit.kt` — the rename/delete model:

- `ROLE_NAME_MAX_LENGTH = 254` — the wire's own
  Variable 1 field: 255 bytes including the NUL, so 254
  characters of name. The keyboard types ASCII only, so
  characters are bytes. No shorter cap is enforced — the
  template and the viewer name none; the grid enforces
  its own.
- `EVERYONE_ROLE_ID = UUID(0, 0)` and `isEveryoneRole` —
  the Everyone role is refused by id, never by name
  (a group could name another role "Everyone").
- `validateRoleRename` refuses Everyone, a blank draft,
  an unchanged name, and a too-long draft; `validateRoleDelete`
  refuses Everyone only.
- `RoleDelete` is the two-tap arm (the `MemberEject`
  shape, step 69): `toggleArmed`, `tap` returning
  NotArmed / FirstTap / Confirm, `clearPending`,
  `disarm` — keyed group+role, so a tap on a different
  role re-targets instead of confirming.
- `VrGroupRoles.withRenamed` renames the role in the
  store and re-sorts by name (the `listedRoles` order);
  `withoutRole` drops the role and counts the total down
  by one, floored at the list size (the step-69 idiom).
  Both are no-ops for an absent role id.

## The send

`RegionConnect.renameGroupRole(groupId, role, newName)`
and `RegionConnect.deleteGroupRole(groupId, roleId)` —
a reliable `GroupRoleUpdate` carrying the one update;
false, sending nothing, when not CONNECTED, with no
circuit, or for the Everyone role. No powers gating:
the shell does not check whether the wearer holds the
"Create / Delete / Rename Roles" powers before sending
— the grid enforces it, silently (the step-72 rule).

## The view

The role detail's RENAME / DELETE row sits at y 0.4688,
0.4297 × 0.0859 each — the friend view's ACCEPT /
DECLINE halves (step 49) — in the free band between the
details (end y 188 px) and POWERS (y 340 px). Both are
dimmed for the Everyone role.

RENAME opens the VR keyboard prefilled with the role's
name on the new `LoginFormField.ROLE_NAME` ("ROLE NAME",
the zero-rect discipline — the keyboard opens on it from
the role detail view, never from a form tap). DONE
leaves the draft standing; a second RENAME tap applies
it through `renameGroupRole`, and the status names the
result — "RENAMED <name>" / "NOT CONNECTED" /
"CANNOT RENAME EVERYONE". RENAME lights exactly while
a sendable draft stands — the button light is an honest
affordance: a blank, unchanged or too-long draft leaves
it dim.

DELETE arms on the first tap ("DELETE?"), sends on the
second through `deleteGroupRole`, and the status names
the result — "DELETED <name>" / "NOT CONNECTED" /
"CANNOT DELETE EVERYONE". BACK clears the edit state
with the view; a group leave or a fresh login clears it
too; a role that left the store under the detail falls
back to the list, never a dead view.

## What it is not

- No role creation: creating needs a powers decision the
  rename never faces (which powers a new role starts
  with) — it reuses the step-71 powers picker and lands
  as step 74. `MAX_ROLES = 10` (including Everyone),
  from the viewer source, is the create step's constraint.
- No powers gating: the shell does not check the
  wearer's powers before sending — the grid enforces
  them, silently.
- No Layer 2: other residents learn of nothing here —
  the change is the grid's own record, sent, not streamed.

## Verification

ProbeHarness section 127 (13 checks, harness 1970 total):
the 378 number and the 0..5 update-type codes, distinct
from 342 / 345 / 347 / 371; the builder's 88-byte rename
and 80-byte delete bodies and the 119-byte two-update
body read back field-for-field (agent, session, group,
count, role, name, description, title, powers,
updateType, `remaining == 0`); the 1..255 require; the
model (the rename refusals — Everyone / blank /
unchanged / too-long — the delete refusal, the zero-UUID
Everyone test, the arm's toggle / first tap / confirm /
re-target / clear / disarm, the store's rename + re-sort
and drop + count-down, the absent-id no-ops); the connect
sends (reliable, true; the rename carrying
RC_UPDATE_ALL with the role's record, 109 bytes for the
"Commanders" rename; the delete carrying RC_DELETE with
empty strings and zero powers; before connect false,
sending nothing; the Everyone role refused without
sending); the layout (the halved rects, exact; the gaps
reading as no hit; POWERS and BACK still hitting); the
renders (RENAME / DELETE teal, dimmed for Everyone,
"DELETE?" lit while armed, RENAME lit exactly while a
sendable draft stands, nothing drawn without a role).
The two feed blob-sha checks moved with the trunk port
(Wire `f5b3539e…`, Messages `13fbe621…`). The
`LoginFormLayout.rect` and the activity's form-tap
`when` each gained the `ROLE_NAME` zero-rect / unreachable
branch the new enum entry made exhaustive — the first
verify run caught both.

Still owed: first run on a Quest.
