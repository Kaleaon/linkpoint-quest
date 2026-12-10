# M6 step 201 — the contents-copy picked-row mark

UNVERIFIED-ON-DEVICE until a real Quest runs it.

Step 200's doc named this in "What is NOT here": after BACK
from the destination-folder picker, the COPY arm and the pick
stood, but no row said which item was picked — the wearer had
to remember, or tap a row and re-pick. The inventory row has
carried exactly this mark since step 44; the contents row now
does too.

## What landed

- `isTaskCopyPending(item, pendingCopyId)` in
  `VrTaskInventory.kt`: the item id is the picked one. Keyed
  on the item id alone — a different item sharing a name or
  an asset never marks, and no pick (null) marks nothing.
- `taskContentsRowLine` gains `pendingCopyId` (default null):
  the picked row reads `NAME (TYPE) (COPY?)`, after any
  ` (PLAYING)` mark (step 196), so a playing picked animation
  reads `Wave (Animation) (PLAYING) (COPY?)`. A blank name
  reads `Landmark (COPY?)` — the type label alone, the row's
  standing discipline.
- `TaskInventoryPanelState.pendingCopyId` carries the pick
  into the render (the inventory panel's `pendingCopyId`
  shape); the pixels cache already keys on the whole state,
  so a pick landing or clearing redraws the mark.
- The activity feeds it from the standing pick
  (`taskCopyPending?.itemId`). Disarming COPY now drops the
  pick with the arm: previously the pick survived behind a
  disarmed arm, and a re-arm would have resurrected it —
  with a visible mark that would read as a pick the wearer
  never made this time. The mark names the pick, never a
  completed copy; it clears with the pick (successful send,
  disarm, open / close, fresh login — the step-200 clears).

No new wire, no trunk file changed, so no SEAM entry is owed.

## Verify

Harness section 255: 4 checks (only the picked item marks;
the row line with and without a name; PLAYING then COPY?;
the panel render differs for the picked row and is identical
for another pick), 3415 total. `verify.sh` exit 0,
"M2 verify OK".

## What is NOT here

- Moving a no-copy item out of your own object landed as
  step 202 (docs/M6-TASK-MOVE.md): the MOVE arm beside COPY,
  the shared destination picker titled "MOVE TO" as its
  confirm shape.
- The Asset Blacklist, per-account and persisted, only if Joe
  wants it (step-150 doc).
