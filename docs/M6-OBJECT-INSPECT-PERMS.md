# M6, step 82 — the everyone + next-owner permission lines on the object inspector (Dec 7, 2026)

The step-81 inspector answered what a touched object is —
its name, description, owner, group, owner permissions and
sale state — but it showed the owner mask only. A wearer
who does not own the object could not read what *they* may
do with it, and a wearer about to receive one could not
read what they will be able to do with it once it changes
hands. This step renders the two masks the step-81 record
already carried: EVERYONE, what anyone may do with the
object, and NEXT OWNER, what the next owner may do with it
once it changes hands — the two lines the flat viewer's
properties floater shows beside the owner mask.

## What landed

- `inspectEveryoneLine` / `inspectNextOwnerLine` in
  `VrObjectInspect.kt`: the everyone / next-owner mask's
  words through the same `permWords` the PERMS line rides —
  the wiki's PERM_ALL order (Move/Modify/Copy/Transfer), so
  a full mask reads "MOVE MODIFY COPY TRANSFER" on all three
  lines and a reader comparing against the wiki finds the
  same order. An empty mask reads "EVERYONE: NONE" /
  "NEXT OWNER: NONE", never a blank row. No new wire, no
  new model field, no trunk change — the record already
  carried both masks, so no SEAM entry is owed.
- The two rows on the inspector panel
  (`VrObjectInspectPanel.kt`): `everyoneRow` at y 0.6172
  (316 px) and `nextOwnerRow` at y 0.6797 (348 px), in the
  free band between SALE (284 px) and BACK (392 px), at the
  log's 32 px pitch and the other rows' width — the panel
  gains two rows and no new shape, and BACK, the status
  line, and every earlier row stand exactly where they
  were. The view now reads NAME / DESCRIPTION / OWNER /
  GROUP / PERMS / SALE / EVERYONE / NEXT OWNER. BACK is
  still the only hit; the hit test is untouched.
- The step-81 doc's later-chunk paragraph now points here:
  the everyone + next-owner lines are no longer a later
  chunk.

## What is NOT here

- The group mask: the record carries it, and the flat
  viewer's floater shows it — LANDED as step 116
  (docs/M6-OBJECT-INSPECT-GROUP-PERMS.md): the GROUP PERMS
  row renders it, and the layout decision is a re-pitch of
  the field rows to the renderer's 28 px line pitch, not a
  squeeze. The group mask answers what the object's group
  may do with it, which is a different question from what
  the wearer or the next owner may do.
- The base mask: landed as step 155 (docs/M6-OBJECT-INSPECT-BASE-PERMS.md) — it reads as BASE PERMS, the ceiling the other masks sit under.
- The sale-type word (original / copy / contents): LANDED as
  step 83 (docs/M6-OBJECT-INSPECT-SALE-TYPE.md) — verified
  three ways against the wiki, linkpoint-base and the trunk,
  and rendered on the SALE line now.
- A refresh for a re-inspected object: LANDED as step 84
  (docs/M6-OBJECT-INSPECT-REFRESH.md) — a cached entry
  re-asks on reopen, the old record staying visible while
  the refresh is in flight.

## Verification

ProbeHarness section 136 (4 checks, harness 2058 total):
the lines (the everyone mask reading "EVERYONE: MOVE" on
the fixture, "EVERYONE: NONE" on an empty mask, all four
words on a full mask; the next-owner mask reading
"NEXT OWNER: TRANSFER" on the fixture, "NEXT OWNER: NONE"
on an empty mask, all four words on a full mask), the
layout (both rows at the log's 32 px pitch below SALE, the
same width and height as the other rows, the NEXT OWNER
row ending clear of BACK), and the render (a loaded panel
with the fixture masks differs from one with both masks
off, and differs from one with either mask alone off — so
each line draws from its own mask, and a panel with the
everyone mask off differs from one with the next-owner
mask off). The Android compile + NDK compile + host probes
+ M2 verify ride `verify.sh`, as usual. First run on a
Quest is still owed.

## Remote sha

Landed Dec 7, 2026 (remote `0471076ac46ab509c93e380abc0d1aabd52514d9`). Still UNVERIFIED-ON-DEVICE: nothing here has run on a Quest.
