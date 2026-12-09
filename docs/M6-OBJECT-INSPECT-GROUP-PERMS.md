# M6, step 116 — the group permission line on the object inspector (Dec 8, 2026)

Landed Dec 8, 2026 (remote `4a0b1d73ea0ec501249aba8b9ab862c618a8e608`). Still UNVERIFIED-ON-DEVICE: nothing here has run on a Quest.

The step-81 inspector answered what a touched object is — its
name, description, owner, group, owner permissions and sale
state — and step 82 rendered the two masks beside the owner
mask that answer what a wearer who does not own the object may
do with it (EVERYONE) and what the next owner may do once it
changes hands (NEXT OWNER). One mask the step-81 record already
carried still read nowhere: GROUP, what the object's group may
do with it. The step-82 doc named it a later chunk's layout
decision, not a squeeze — the next row down would have touched
BACK. This step is that layout decision.

## What landed

- `inspectGroupLine` in `VrObjectInspect.kt`: the group
  mask's words through the same `permWords` the PERMS line
  rides — the wiki's PERM_ALL order (Move/Modify/Copy/
  Transfer), so a full mask reads "MOVE MODIFY COPY
  TRANSFER" on all four lines and a reader comparing against
  the wiki finds the same order. An empty mask reads
  "GROUP PERMS: NONE", never a blank row. No new wire, no
  new model field, no trunk change — the record already
  carried the mask, so no SEAM entry is owed.
- The label reads GROUP PERMS, not GROUP: the GROUP row
  already names the group, and this row names what the group
  may do — the same distinction the PERMS row (the owner
  mask) keeps from the OWNER row (the owner's name).
- The GROUP PERMS row on the inspector panel
  (`VrObjectInspectPanel.kt`): `groupPermsRow` at y 0.6484375
  (332 px), in the same shape as the other rows — the view
  now reads NAME / DESCRIPTION / OWNER / GROUP / PERMS /
  SALE / EVERYONE / NEXT OWNER / GROUP PERMS. BACK, the
  status line, and every button stand exactly where they
  were; the hit test is untouched (the inspector has no row
  hits).
- The layout decision: the field rows re-pitch from the
  log's 32 px pitch to the renderer's 28 px line pitch
  (0.0546875) — NAME 52, DESCRIPTION label 80, the wrapped
  DESCRIPTION lines 108/136, OWNER 164, GROUP 192, PERMS
  220, SALE 248, EVERYONE 276, NEXT OWNER 304, GROUP PERMS
  332, ending at 360 px with 32 px clear of BACK at 392.
  The text is 14 px tall in a 28 px pitch, so 14 px of air
  stays between baselines — the re-pitch is a layout
  decision, not a squeeze. Every field row moves; no other
  row does. The row fractions are exact dyadic values
  (denominator 128 or less), so the pitch chain is exact at
  0.0546875 and the harness pins it to 1e-4. The step-82
  doc's later-chunk paragraph now points here: the group
  mask is no longer a later chunk.

## What is NOT here

- The base mask: landed as step 155 (docs/M6-OBJECT-INSPECT-BASE-PERMS.md) — it reads as BASE PERMS, the ceiling the other masks sit under.
- A group line anywhere else: the inspector is the only
  view that renders an object's masks; no other view grows
  one.
- The -2 preset discrepancy (docs/M6-OBJECT-PAY.md): the
  grid's actual bytes for an unset price are still
  unverified — a live-grid check settles it, not this step.

## Verification

ProbeHarness section 170 (3 checks, harness 2363 total): the
line (the group mask reading "GROUP PERMS: COPY" on the
fixture, "GROUP PERMS: NONE" on an empty mask, all four
words on a full mask), the layout (all ten field rows at the
28 px pitch — the DESCRIPTION area spanning two lines, the
GROUP PERMS row last at the same width and height as the
other rows, ending clear of BACK), and the render (a loaded
panel with the group mask set differs from one with it off,
and differs from one with the everyone or the next-owner
mask off — so each line draws from its own mask, and a panel
with the group mask off differs from one with the everyone
mask off). The Android compile + NDK compile + host probes
+ M2 verify ride `verify.sh`, as usual. First run on a
Quest is still owed.
