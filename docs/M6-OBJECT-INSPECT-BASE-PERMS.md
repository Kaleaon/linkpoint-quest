# M6, step 155 — the base permission line on the object inspector (Dec 9, 2026)

Dec 9, 2026 (remote 10ccbfaf). The step-81 inspector answered what a touched
object is — its name, description, owner, group, owner
permissions and sale state — and steps 82 and 116 rendered
the masks beside the owner mask that answer what a wearer
who does not own the object may do with it (EVERYONE), what
the next owner may do once it changes hands (NEXT OWNER),
and what the object's group may do with it (GROUP PERMS).
One mask the step-81 record already carried still read
nowhere: BASE, what the object itself may do. The step-116
doc called the group mask "the last mask the step-81 record
carried that the inspector did not render" — it was one of
two, and the base mask is the other. This step renders it,
and the five masks the record carries are all rendered now.

The base mask is the ceiling the other masks sit under, not
a permission any one party holds: a base without COPY
explains why no mask below it can grant COPY, and a base
without TRANSFER explains why the owner cannot transfer
the object on. On most objects the base mask is
everything-granted, so the line reads the full four words
and earns its row exactly when it does not — a restricted
base is the one the wearer needs to see.

## What landed

- `inspectBaseLine` in `VrObjectInspect.kt`: the base
  mask's words through the same `permWords` the PERMS line
  rides — the wiki's PERM_ALL order (Move/Modify/Copy/
  Transfer), so a full mask reads "MOVE MODIFY COPY
  TRANSFER" on all five lines and a reader comparing against
  the wiki finds the same order. An empty mask reads
  "BASE PERMS: NONE", never a blank row. No new wire, no
  new model field, no trunk change — the record already
  carried the mask, so no SEAM entry is owed.
- The label reads BASE PERMS, not BASE: the row names what
  the base may do — the same distinction the PERMS row (the
  owner mask) keeps from the OWNER row (the owner's name),
  and the GROUP PERMS row keeps from the GROUP row.
- The BASE PERMS row on the inspector panel
  (`VrObjectInspectPanel.kt`): `basePermsRow` at y 0.703125
  (360 px), in the same shape as the other rows — the view
  now reads NAME / DESCRIPTION / OWNER / GROUP / PERMS /
  SALE / EVERYONE / NEXT OWNER / GROUP PERMS / BASE PERMS.
  BACK, the status line, and every button stand exactly
  where they were; the hit test is untouched (the inspector
  has no row hits).
- The layout decision: none rides this step — the row takes
  the one pitch the step-116 re-pitch left free after GROUP
  PERMS (360 px, ending at 388 px with 4 px clear of BACK
  at 392), so no row moves. The text is 14 px tall in a 28
  px pitch, so the row's text stands 11 px clear of BACK —
  the same air the other rows keep between baselines, and
  the row rect itself leaves 4 px. The step-116 doc's
  "last mask" claim is corrected in the step-116 paragraph
  of `VrObjectInspectPanel.kt` and in `inspectGroupLine`'s
  doc in `VrObjectInspect.kt`: the group mask was one of
  two unrendered masks, the base mask the other.

## What is NOT here

- A base line anywhere else: the inspector is the only
  view that renders an object's masks; no other view grows
  one.
- The -2 preset discrepancy (docs/M6-OBJECT-PAY.md): the
  grid's actual bytes for an unset price are still
  unverified — a live-grid check settles it, not this step.
- First run on a Quest.

## Verification

ProbeHarness section 209 (3 checks, harness 2844 total): the
line (the base mask reading "BASE PERMS: COPY" on the
fixture, "BASE PERMS: NONE" on an empty mask, all four
words on a full mask), the layout (the BASE PERMS row one
pitch below GROUP PERMS at the same width and height as the
other rows, ending clear of BACK), and the render (a loaded
panel with the base mask set differs from one with it off,
and differs from one with the everyone or the group mask
off — so each line draws from its own mask, and a panel
with the base mask off differs from one with the everyone
mask off). The Android compile + NDK compile + host probes
+ M2 verify ride `verify.sh`, as usual. First run on a
Quest is still owed.

## Still owed

- First run on a Quest.
- The Asset Blacklist, per-account and persisted, only if Joe
  wants it (step-150 doc).

## Next

Unlisted — the inspector now renders all five permission
masks the grid sends; the next genuinely workable M6 piece is
the next run's call.
