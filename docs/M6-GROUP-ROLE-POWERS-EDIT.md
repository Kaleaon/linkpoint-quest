# M6, step 76 — edit a live role's powers from VR

Landed Dec 7, 2026 — remote `8f27c95565fead6f828798634f5674dabee9ef96` — UNVERIFIED-ON-DEVICE until a real Quest runs it.

## What it is

POWERS on the role detail opens that role's powers as a
read (step 71); the powers view now gains an EDIT POWERS
button — full width, teal, in the free band between the
rows and the footer, the CREATE ROLE button's shape —
opening a fourth mode, POWERS_EDIT, that lists the
step-74 create picker's toggleable lines (all 47 named
powers under their section headers, nine lines a page)
seeded from the role's current mask instead of zero, with
APPLY in the same free band, lit exactly while the draft
differs from the role's mask. A row tap toggles that
power; a section header tap toggles nothing. APPLY sends
the edit; BACK returns to the powers view with the draft
cleared, so reopening starts on the role's current mask.

## The wire

`GroupRoleUpdate` (Low 378), the step-73 builder — no
trunk file changed, no new wire, no SEAM entry is owed.

Each edit sends RC_UPDATE_ALL (3) carrying the role's
whole record with the new mask — the rename's rule, since
the grid sends no reply and the viewer sends the whole
record with its change type, never a field alone. The
viewer's `llgroupmgr.cpp` would compute RC_UPDATE_POWERS
(2) for a powers-only change; the shell follows Lumiya's
`SetRoleProperties` (3 for an existing role) and the
step-73 rename instead, so one code path covers the name,
the description, the title and the powers — the grid
accepts RC_UPDATE_ALL for any existing-role edit.

A powers edit on the harness fixture role ("Officers" /
"Runs things." / "Officer", mask 0xFF → 0x1FF) is 107
bytes (80 + 8 + 12 + 7) — the 80-byte base the step-73 doc
names (AgentData 32 + GroupID 16 + count 1 + RoleID 16 +
Powers 8 + UpdateType 1 + the three `str1` length bytes
and NULs, 6) plus the three field lengths. An Everyone
powers edit (name "Everyone", empty description and
title) is 88 bytes (80 + 8 + 0 + 0).

## The model

`VrGroupRoleEdit.kt` gains the powers draft and its
validation:

- `RolePowersDraft` — the create picker's
  `RoleCreatePowers` shape, seeded from the live role's
  mask instead of zero: `granted` / `toggle` (named bits
  only — an unnamed bit is never a pick, so toggling one
  is a no-op) / `namedCount`. The draft is an immutable
  value; the activity holds it beside the role it belongs
  to.
- `validateRolePowers` refuses only an unchanged mask
  ("POWERS UNCHANGED") — a no-op write the grid would
  ignore. A zero mask is NOT refused: clearing every
  power is a real edit, where a blank name is refused — a
  role may hold no powers, where it may not carry no
  name.
- `VrGroupRoles.withEditedPowers` records the edit in the
  store — the other fields stand, so the row does not
  re-sort (the name never moves here). A no-op for an
  absent role id.

## The Everyone rule

The Everyone role's powers ARE editable here, unlike its
name, description and title: the stock viewer's
role-properties panel disables the name / description /
title fields for Everyone but leaves the abilities
editable — that is how group owners grant powers to all
members, and a group whose Everyone role could never
change its powers could never grant or revoke one. No
Lumiya, base or trunk source in this workspace carries a
role editor to prove the floater's rule against (Lumiya
has no SetRoleProperties, base has no 378 surface, the
trunk has no role UI), so the rule rides as
viewer-derived and UNVERIFIED-ON-DEVICE like everything
else — and the harness pins the behaviour, so a grid that
refuses an Everyone powers edit shows up as a send the
grid ignores, corrected by the next role-list reply's
wholesale re-state (the step-70 rule).

## The send

`RegionConnect.editGroupRolePowers(groupId, role,
newPowers)` — a reliable `GroupRoleUpdate` carrying the
one RoleData update with RC_UPDATE_ALL; false, sending
nothing, when not CONNECTED or with no circuit. No
powers gating: the shell does not check whether the
wearer holds the "Assign and Remove Abilities in Roles"
power before sending — the grid enforces it, silently
(the step-72 rule).

## The view

The powers view's EDIT POWERS button sits at y 340..384
px, the list layout's create rect — the band the powers
view previously left as dead space (a tap there was a
no-op until this step). It is live for the Everyone role
too, never dimmed for it. The editor is the
`GroupRolesPanelMode.POWERS_EDIT` mode: the title
carries the draft's named count and the page ("POWERS
(n)"), the rows are the step-74 pick lines with "[X] " /
"[ ] " marks, APPLY sits in the same free band, lit
exactly while the draft differs (the hover fill, the
create composer's idiom) and dimmed otherwise, and PREV
/ BACK / NEXT walk the seven pages in the footer. The
editor opens on the listed join's role, so a role that
left the store under its powers view never opens a stale
editor; a role that left under the editor closes it with
the detail, and a group that left the membership or a
fresh login clears the draft with the view. A reply
landing while the editor is open never resets the draft
— the draft is the wearer's in-progress edit — but the
APPLY validation reads the live role each frame, so a
grid that already holds the draft mask answers "POWERS
UNCHANGED" instead of sending a no-op. On a successful
send the editor closes back to the powers view, so the
wearer sees the new powers at once, and the status reads
"POWERS SET"; on a failed send the draft stands, so the
wearer retries from the same editor.

## What it is not

- No powers gating: the shell does not check the wearer's
  powers before sending — the grid enforces them,
  silently.
- No unknown-bits editing: the picker lists the 47 named
  powers only, like the create picker — a role carrying
  an unnamed bit (bit 0, bit 46, anything above 48) keeps
  it, because the edit sends the whole record with the
  draft mask built from the role's current one, and the
  draft can only toggle named bits. An unnamed bit is
  never cleared by an edit that never touched it.
- No Layer 2: other residents learn of nothing here —
  the change is the grid's own record, sent, not streamed.

## Verification

ProbeHarness section 130 (9 checks, harness 2000 total):
the draft (named-bit toggle, unnamed-bit no-op, granted
and the named count); the validation (unchanged refused,
a changed mask and a zero mask allowed, Everyone allowed);
the store's powers edit in place without re-sorting and
the absent-id no-op; the connect send (reliable, 107
bytes for the fixture edit, read back field-for-field
with RC_UPDATE_ALL and the new mask); before connect
sending nothing and the Everyone role sending (88 bytes,
read back field-for-field with the zero UUID); the layout
(the band hit reading APPLY, the gaps and non-finite UV
reading no hit); the powers render (EDIT POWERS teal in
the free band); the editor render (granted powers bright
against ungranted dim, APPLY lit while the draft differs
and dimmed while it does not); the paging (60 pick lines,
seven pages, first against last).
Verify note: verify.sh Dec 7, 2026 — ProbeHarness 2000 checks, 0 failures (section 130: 9/9); Android compile clean (pre-existing warnings only); native host tests all 0 failures; "M2 verify OK", exit 0.
Still owed: first run on a Quest.
