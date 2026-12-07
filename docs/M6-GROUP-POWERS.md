# M6, step 71 — a role's named powers, read from VR

Landed Dec 7, 2026 — remote `2db95ae3178197b6db8822c5a67ff936d9fe8e1b` — UNVERIFIED-ON-DEVICE until a real Quest runs it.

## What it is

POWERS on the role detail opens that role's powers —
not as a hex mask, which no wearer can read, but as the
names the viewer itself lists for them, grouped under
the sections the viewer lists them in. An Owner reads
all 47; an ordinary role reads the handful the grid
gave it. A mask with a bit no name covers — bit 0, bit
46, or anything above bit 48 — says so on its own line
("UNKNOWN POWERS: BITS 0, 46, 49-63"), never inventing
a name and never silently dropping the bit.

## The model

`VrGroupPowers.kt` — `GROUP_POWERS`, `GroupPowerLine`,
`groupPowerLines`, `namedPowerCount`,
`unknownPowerBits`, `unknownPowerBitsLabel`,
`groupPowersTitle`, `powerLinesPageCount` /
`powerLinesPageRows`:

- The table is Lumiya's `SLGroupInfo` table verbatim
  (`lumiya-repair/decompiled/lumiya-jadx/sources/com/
  lumiyaviewer/lumiya/slproto/users/SLGroupInfo.java`) —
  the same heritage the step-70 wire numbers were
  calibrated against. 47 single-bit powers, bits 1..45,
  47 and 48. The table's other three constants ride
  nowhere: `GP_NO_POWERS` (0) and `GP_ALL_POWERS` (-1)
  are not powers, and `GP_LAND_RETURN`
  (281500746514432) is the composite of the three return
  bits — the three bits render on their own, and an
  all-powers mask renders as all 47 named powers plus
  the unknown-bits line.
- The labels are the Second Life wiki's ability names
  (wiki.secondlife.com/wiki/Group — "Group Role
  Abilities", in the order the viewer lists them) where
  the wiki names the ability, and the constant's own
  name rendered readable where it does not — the chat,
  notice, proposal, hold-event, gardening and
  visible-in-directory powers are newer than the wiki's
  table. The sections are the wiki's — Membership,
  Roles, Group Identity, Parcel Management, Parcel
  Identity, Parcel Settings, Parcel Powers, Parcel
  Access, Parcel Content, Object Management, Accounting
  — with Chat and Notices as the model's own headings
  for the powers the wiki's table never listed, and the
  proposals under Accounting, where the wiki puts the
  group's money.
- One section assignment is an inference, not a wiki
  line: the wiki's Parcel Access section lists four
  abilities and the table holds four bits in that
  cluster (manage allowed / banned / passes + the admin
  bit), so `GP_LAND_ADMIN` reads as "Eject and freeze
  Residents on parcels", the fourth ability — the same
  cluster-count calibration step 70 used for the wire
  numbers.
- The lines group the granted powers under one header
  per section — the sections in the order they first
  appear in bit order, the powers in bit order within
  their section — so a section appears once even though
  the sections interleave in bit order (CHAT's bits sit
  at 16, 27 and 37, PARCEL POWERS' at 23..26, 28 and 41;
  a bit-order walk would repeat each header), and the
  unknown-bits line closes the list when any unknown bit
  stands. The unknown-bits label collapses consecutive
  bits to ranges ("BITS 0, 46, 49-63"), so an all-powers
  mask reads as one short line instead of seventeen
  numbers.

## The view

The role detail gains a POWERS button — full width,
teal, badged with the named count ("POWERS (8)"), the
teleport HISTORY button's shape (step 60) in the free
band between the details and BACK — opening the powers
view, a third mode of the roles panel. The view reuses
the roles list's layout (nine lines a page, PREV / BACK
/ NEXT in the footer) with its own lines: a section
header dim, a granted power bright, the unknown-bits
line dim; "NO POWERS GRANTED" when the mask grants
nothing at all. The rows open nothing — the view is a
read, so a row tap is a no-op. BACK returns to the
role detail; BACK on the detail closes the powers view
with it. A role that left the store under its powers
view falls back to the list; a group that left the
membership closes the view; a fresh login clears the
store with the view. The open role comes from the
listed join in every arm, so a reply landing while the
view is open re-sorts it the same frame, like the
detail. No new wire: the mask rides the role the
`GroupRoleDataReply` already carried, and
`GroupRoleRow` carries it from the row (step 70's
`fromRole`).

## What it is not

- No role assignment: putting members in roles
  (GroupRoleChanges, Low 342) is still a later chunk —
  this step only reads the list and names its powers.
- No power editing: assigning or removing abilities in
  a role is the same later chunk — the powers view is a
  read.
- No Layer 2: other residents learn of nothing here —
  the powers are the grid's own record, read, not sent.

## Verification

ProbeHarness section 125 (16 checks, harness 1942
total): the table (47 single-bit powers, ascending, no
duplicates, Lumiya's values spot-checked, bits 0 and 46
unnamed); the composite return as the three return bits,
not a table entry; the named count (0, 0xFF, 9, -1, the
composite); the lines (grouping, one header per
section, bit order); the empty mask; the unknown bits
(0xFF none, bits 0 + 46, -1 seventeen); the range label
(single bit, two bits, a run, the full all-powers list);
the all-powers lines (13 sections + 47 powers + the
unknown line); the labels (ASCII, non-blank, unique)
and the thirteen sections; the paging (nine lines,
clamped stale page); the title (count + page); the row
carrying the mask; the detail hit-test (POWERS on its
rect, BACK, nothing else); the detail render (POWERS
teal with the count, nothing without a role); the
powers render (bright powers under dim headers, the
empty state); the powers paging (first page against
last). Still owed: first run on a Quest.
