# M6, step 75 — edit a group role's description / title from VR

Landed Dec 7, 2026 — remote `602aee12de9ac615dd3066a45e3370e60386b384` — UNVERIFIED-ON-DEVICE until a real Quest runs it.

## What it is

The role detail gains a DESCRIPTION / TITLE halved row
below RENAME / DELETE, in the free band between the
details and POWERS. Each button behaves like RENAME:
first tap opens the VR keyboard prefilled with the
role's current text; DONE leaves the draft standing,
and a second tap applies it. The difference from
RENAME is what a blank draft means: a blank name is
refused, but a blank description or title is a real
edit — it clears the field. A role may carry no
description and no title; it may not carry no name.

## The wire

`GroupRoleUpdate` (Low 378), the step-73 builder — no
trunk file changed, no new wire, no SEAM entry is owed.

Each edit sends RC_UPDATE_ALL (3) carrying the role's
whole record with the one changed field — the rename's
rule, since the grid sends no reply and the viewer
sends the whole record with its change type, never a
field alone. The viewer's `llgroupmgr.cpp`
`setRoleData` would compute RC_UPDATE_DATA (1) for a
data-only change; the shell follows Lumiya's
`SetRoleProperties` (3 for an existing role) and the
step-73 rename instead, so one code path covers the
name, the description and the title — the grid accepts
RC_UPDATE_ALL for any existing-role edit.

A description edit of "Runs the whole group." is 116
bytes (80 + 8 + 21 + 7); a title edit to "Commander"
is 109 bytes (80 + 8 + 12 + 9) — the 80-byte base the
step-73 doc names (AgentData 32 + GroupID 16 + count 1
+ RoleID 16 + Powers 8 + UpdateType 1 + the three
`str1` length bytes and NULs, 6) plus the three field
lengths.

## The model

`VrGroupRoleEdit.kt` gains the description / title
validation:

- `ROLE_DESCRIPTION_MAX_LENGTH = 254` and
  `ROLE_TITLE_MAX_LENGTH = 254` — the wire's own
  Variable 1 field holds 255 bytes including its NUL,
  so the text caps at 254 bytes — the same rule as the
  name, since both ride the same RoleData block. The
  keyboard types ASCII only, so characters and bytes are
  the same here.
- `validateRoleDescription` / `validateRoleTitle`
  refuse the Everyone role ("CANNOT EDIT EVERYONE"),
  an unchanged draft ("DESCRIPTION UNCHANGED" /
  "TITLE UNCHANGED"), and a too-long draft
  ("DESCRIPTION TOO LONG" / "TITLE TOO LONG"). A blank
  draft is NOT refused — it clears the field.
- `VrGroupRoles.withEditedDescription` /
  `withEditedTitle` record the edit in the store — the
  other fields stand, so the row does not re-sort (the
  name never moves here). Both are no-ops for an absent
  role id.

## The send

`RegionConnect.editGroupRoleDescription(groupId, role,
newDescription)` and `RegionConnect.editGroupRoleTitle
(groupId, role, newTitle)` — a reliable
`GroupRoleUpdate` carrying the one RoleData update with
RC_UPDATE_ALL; false, sending nothing, when not
CONNECTED, with no circuit, or for the Everyone role
(the zero UUID). No powers gating: the shell does not
check whether the wearer holds the "Change Role Names,
Titles, and Descriptions" power before sending — the
grid enforces it, silently (the step-72 rule).

## The view

The role detail's DESCRIPTION / TITLE row sits at y
0.5703, 0.4297 × 0.0859 each — the RENAME / DELETE
halves' shape — in the free band between RENAME /
DELETE (ending y 284 px) and POWERS (y 340 px). Both
are dimmed for the Everyone role, and each lights
exactly while a sendable draft stands for it.

DESCRIPTION opens the VR keyboard prefilled with the
role's description on the new `LoginFormField
.ROLE_DESCRIPTION` ("DESCRIPTION", the zero-rect
discipline — the keyboard opens on it from the role
detail view, never from a form tap); TITLE the same on
`LoginFormField.ROLE_TITLE` ("TITLE"). DONE leaves the
draft standing and names the edit on the status line —
"APPLY DESCRIPTION TO <draft>" / "APPLY TITLE TO
<draft>", or "CLEAR DESCRIPTION" / "CLEAR TITLE" when
the draft is blank, or the refusal when it cannot be
sent. A second DESCRIPTION / TITLE tap applies it
through `editGroupRoleDescription` /
`editGroupRoleTitle`, and the status names the result —
"DESCRIPTION SET" / "TITLE SET" / "NOT CONNECTED" /
"CANNOT EDIT EVERYONE". BACK clears the edit state
with the view; a group leave or a fresh login clears it
too; a role that left the store under the detail falls
back to the list, never a dead view; a deleted role's
drafts clear with it, so none of them ever applies to
another role.

## What it is not

- No powers editing: a role's powers are read on the
  POWERS view (step 71) and picked on the create picker
  (step 74) — changing a live role's powers is a named
  later chunk, not this step's scope.
- No powers gating: the shell does not check the
  wearer's powers before sending — the grid enforces
  them, silently.
- No Layer 2: other residents learn of nothing here —
  the change is the grid's own record, sent, not streamed.

## Verification

ProbeHarness section 129 (9 checks, harness 1991 total):
the Variable 1 caps and the description / title
refusals — Everyone / unchanged / too-long, and the
blank draft sending (clearing); the store's
description / title edits in place without re-sorting
and the absent-id no-ops; the connect sends (reliable,
116 bytes for the description edit and 109 for the
title edit, read back field-for-field with
RC_UPDATE_ALL; before connect false, sending nothing;
the Everyone role refused without sending); the layout
(the DESCRIPTION / TITLE halves, the gaps between the
rows and below the row reading as no hit, RENAME /
POWERS / BACK still hitting); the renders
(DESCRIPTION / TITLE teal, dimmed for Everyone, each
lit while its draft stands, the other dimmed).
Verify note: three runs. Run 1 was lost to a tail pipe (no
result). Run 2: harness 1990 passed, 1 failed — the
description-send check, caused by my own test arithmetic
(117 vs the true 116 bytes; "Runs the whole group." is 21
chars, not 22); corrected in the test and in this doc. Run 3
(full, clean): ProbeHarness 1991 checks, 0 failures; the
android compile against android.jar passed (pre-existing
warnings only); the native host probe / session / swapchain
/ copy / frame / sample / filament / quad / face tests all
passed; verify ended "M2 verify OK".

Still owed: first run on a Quest.
