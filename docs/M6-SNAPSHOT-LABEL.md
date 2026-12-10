# M6 step 188 — the Snapshot label on inventory rows

Dec 10, 2026 (remote 97b7067e19028b8e39edb5b2f83910cb6cd10b55). The step-187 doc's named gap: the
snapshot preview opened from the tap, but the row still read "(Item)" — the label table carried
no Snapshot entry, so the kind was named only by the preview it opened, not by its label. A
wearer scanning the list could not tell a snapshot from any other unlabelled item until they
tapped it. This step gives the row its name.
Still UNVERIFIED-ON-DEVICE: first run on a Quest.

## What landed

- The label (`core/model/Models.kt`, the vendored trunk file): `assetTypeLabelFor` now carries
  `15 -> "Snapshot"`, in ascending order between Body Part (13) and Animation (20) — one line,
  no other entry touched. The wording follows the table's own plain-name convention ("Texture",
  "Calling Card", "Body Part") and Lumiya's `IT_SNAPSHOT(15)` / the SL wiki's AT_SNAPSHOT, the
  same sources step 187 used for the kind rule.
- The row reads it: `VrInventoryPanel`'s `InventoryEntry.Item.describe()` reads the label from
  the same table, so a snapshot row now reads "NAME (Snapshot)" and a blank-named one reads
  "Snapshot" (the describe fallback), never a blank row. The offer view reads it too:
  `PendingOffer.InventoryOffer.assetTypeLabel` is the same table, so a snapshot offer carries
  the Snapshot label.
- The table is shell-maintained in the vendored copy: the android trunk at head `df950a1`
  carries no `assetTypeLabelFor` at all (verified by grep — the flat viewer's trunk has no
  label table, and no "Snapshot" string anywhere in its sources), so there was no trunk entry
  to port from. The label lands in the shell's copy with a SEAM.md divergence note, the
  step-16/41/66/70 class: a future trunk re-vendor must preserve it. New Models.kt blob
  `53f8f2b969995acab389f45ba4a462cb17908ebd`; the harness's section-10 blob pin moves with it.

## Verify

Harness section 242: 5 checks; 3326 checks total, 0 failures, exit 0, "M2 verify OK". One run,
green first try — no flake this run. The delivered stdout was elided mid-way (the step-184/185
precedent); the 3326 total is the static `check("` count and all 5 section-242 PASS lines were
seen live in the saved output, plus the updated section-241 check now asserting "Snapshot".
The section-241 check that pinned the old behaviour ("the trunk's label table carries no
Snapshot label — the row reads (Item), the known imperfection") was updated, not deleted: it
now asserts the label and names the step-187 imperfection closed.

## What is NOT here

- No other label was added: the table still reads "(Item)" for asset types no browsable
  inventory row can carry a name for — 4, 14, 16 and the rest stay on the fallback, pinned by
  the harness. A Link (24) never reaches a browsable row (the COF is never merged into the
  browsable inventory, step 18), so it needs no label either.
- No snapshot taking, editing, saving, or applying from VR: the preview shows the snapshot,
  nothing more (step 187).
- No wire change, no new file: the label is one line in the table the row and the offer view
  already read.
