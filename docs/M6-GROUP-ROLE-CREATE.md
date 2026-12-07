# M6, step 74 — create group roles from VR

Landed Dec 7, 2026 — remote `bc98aaa4eb27b0e2c4ea0928d7e5ba3bf58d59a7` — UNVERIFIED-ON-DEVICE until a real Quest runs it.

## What it is

The role list gains a CREATE ROLE button — full width in
the free band between the rows and the footer, teal while
a role can be created, dimmed while the list is still
loading or the group already holds ten roles — opening a
composer: a name box on the VR keyboard, a POWERS (n)
button opening the step-71 powers table as a toggleable
picker, and CREATE, lit exactly while a sendable draft
stands. CREATE sends, the role joins the list, and the
composer closes back to the list.

## The wire

`GroupRoleUpdate` (Low 378), the step-73 builder — no
new wire, no SEAM entry is owed. A create sends
RC_CREATE (4) carrying a fresh random id, the typed
name, empty description and title, and the picked powers
mask. The number and the codes are proven three ways in
the step-73 doc (the template, the SL viewer's
`LLRoleChangeType` 0..5, Lumiya's `SetRoleProperties`
sending 4 for a new role with a fresh random UUID) — the
create is the fourth code the same builder already
carries, so the proof stands without re-proving.

The layout is the template's field-for-field: AgentData
+ GroupData / GroupID + a u8 count + one RoleData block
(RoleID + Name str1 + Description str1 + Title str1 +
Powers u64 + UpdateType u8), reliable. A create of
"Officers" is 88 bytes (48 + 1 + 39 — the RoleData block
is 16 for the id, 10 for the name, 2 each for the empty
description and title, 8 for the powers, 1 for the type:
`str1` carries its length byte beside the NUL, so a
string costs its length + 2). The count is a u8, so
1..255 updates per message — the shell sends one at a
time.

## The model

`VrGroupRoleCreate.kt` — the create validation and the
powers picker:

- `GROUP_MAX_ROLES = 10` — the grid's cap, Everyone
  included (the viewer source's cap, the step-73 doc's
  named constraint). The composer refuses a create past
  it, and the LIST's CREATE button reads dimmed there.
  The count is the grid's reported total, not the listed
  size: a partial list (more than 255 roles, the reply's
  cap) still counts whole.
- `validateRoleCreate` refuses no list yet, the limit, a
  blank name, and a name longer than the wire's Variable
  1 field can carry (254 bytes, `ROLE_NAME_MAX_LENGTH`,
  the step-73 cap). `validateRoleCreateList` is the list
  half alone: opening the composer checks it only, so a
  standing blank draft never bars the composer itself —
  the name is validated when CREATE applies.
- `RoleCreatePowers` is the draft mask, starting at zero:
  a role is born with no powers until the wearer picks
  them (the viewer's own default). Only the step-71
  table's named bits toggle — an unnamed bit is a no-op,
  never a mask the picker cannot show.
- `groupPowerPickLines` lists all 47 named powers under
  their 13 section headers (the step-71 table, verbatim,
  same order as the read view) — 60 lines, 7 pages at
  nine lines a page. No unknown-bits line: a new role's
  mask starts at zero and only named bits can be picked.
- `freshRoleId` is a random UUID — the viewer source's
  own rule. The zero UUID is never a fresh id: that is
  the Everyone role, and the connect refuses a zero id
  without sending.

## The send

`RegionConnect.createGroupRole(groupId, roleId, name,
powers)` — a reliable `GroupRoleUpdate` carrying the one
RoleData update with RC_CREATE (4); false, sending
nothing, when not CONNECTED, with no circuit, or for the
zero UUID. No powers gating: the shell does not check
whether the wearer holds the "Create new Roles" power
before sending — the grid enforces it, silently (the
step-72 rule).

The local record follows the send (the step-38 delete
rule): `VrGroupRoles.withCreated` appends the role with
the fresh id the send carried and counts the total up by
one, only when the send returns true. The grid's next
role reply re-states the list wholesale (the step-70
rule).

## The view

The LIST's CREATE ROLE button sits at y 0.6641, 0.9062
× 0.0859 — the POWERS / HISTORY button's shape — in the
free band between the rows (end y 300 px) and the footer
(y 392 px). A tap on it while dimmed says why ("ROLE
LIST NOT LOADED" / "ROLE LIMIT REACHED"), never a
silent nothing.

The composer (`GroupRolesCreateLayout`, the notice
composer's shape): the NAME box at y 0.1250 (the draft
windowed to the cursor with the caret, "ROLE NAME - TAP
TO TYPE" while empty), POWERS (n) full width at y
0.2969 (badged with the named count), a dim preview
line ("ROLE '<name>' - N POWERS", or "NAME THE ROLE,
PICK ITS POWERS" while blank), and CREATE / BACK halved
at y 0.625. CREATE lights exactly while a sendable draft
stands. NAME opens the VR keyboard on the new
`LoginFormField.ROLE_CREATE_NAME` ("ROLE NAME", the
zero-rect discipline — the keyboard opens on it from the
composer, never from a form tap); DONE leaves the draft
standing, and the status names the create to apply
("CREATE ROLE <name>") or the refusal.

The picker (`GroupRolesPanelMode.PICK`) is the list
layout over the pick lines: a granted power bright with
"[X] ", an ungranted one dim with "[ ] ", a section
header dim — a row tap toggles that power, a header tap
toggles nothing, PREV / NEXT walk the seven pages, BACK
returns to the composer with the picked mask standing.

BACK returns to the list with the draft standing (the
chat draft's rule); a fresh login, a leave, or a
successful create clears it. A role-list reply landing
while the composer is open re-validates the draft the
same frame — CREATE dims the moment the group hits ten
roles. Adding `Create` to the sealed `GroupRolesPanelHit`
made the step-71 powers view's `when` non-exhaustive, so
that branch carries a no-op `Create` arm: the powers
view draws no CREATE ROLE button, and a tap in that
band does nothing there.

## What it is not

- No description or title on the composer: the create
  carries empty strings for both, and the rename (step
  73) edits the name only — editing a role's
  description or title from VR is a named later chunk,
  not this step's scope.
- No powers gating: the shell does not check the
  wearer's powers before sending — the grid enforces
  them, silently.
- No Layer 2: other residents learn of nothing here —
  the change is the grid's own record, sent, not streamed.

## Verification

ProbeHarness section 128 (12 checks, harness 1982 total):
the ten-role cap and the create refusals — no list, the
limit, blank, too-long (and the list half alone); the
picker model (starts empty, toggles named bits only, the
unnamed-bit no-op, the named count); the pick lines (60
lines — 13 sections + 47 powers, no unknown line, the
step-71 order, 7 pages); the create send (reliable, 88
bytes for "Officers", read back field-for-field with
RC_CREATE (4)); the before-connect and zero-UUID
refusals without sending; the fresh id (never zero, two
fresh ids differ); the store's `withCreated` (appends,
re-sorts by name, counts up, the no-list no-op); the
layouts (the LIST's CREATE hit in the free band, the
gaps reading as no hit; the composer's NAME / POWERS /
CREATE / BACK hits); the renders (CREATE ROLE teal,
dimmed while loading or at the limit; the composer with
CREATE dimmed while blank and lit with a name; the
picker with picked powers bright and unpicked dim).
Verify note: run 1 failed on my own test arithmetic
(the create body is 88 bytes, not 85 — `str1` carries
its length byte beside the NUL, so a string costs
length + 2 — and the pick lines group powers by section,
so the order check sorts by bit first); run 2 green,
"M2 verify OK".

Still owed: first run on a Quest.
