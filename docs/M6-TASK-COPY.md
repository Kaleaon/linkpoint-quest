# M6 step 199 — copy a contents item to inventory

Dec 10, 2026 (remote eaef2671dc35553bce66367f526c8fc72e3381e4). A
landmark, gesture or wearable inside an object could not be used
from the contents view — their wire needs an inventory item a task
item is not — and there was no way to take a copy out. Now there
is. Still UNVERIFIED-ON-DEVICE: first run on a Quest.

## What landed

- The COPY arm on the contents view: a COPY button in the free
  band between the rows and the footer (the inventory band's
  geometry), lit while armed; while armed a row tap copies that
  item instead of opening it, and rows draw bright exactly while
  they may be copied. The arm clears on open / close, so a reopen
  never inherits a live arm.
- The gate is the safety rule: `canCopyTaskItem`
  (`VrTaskInventory.kt`) requires the COPY bit in the item's
  owner mask. `MoveTaskInventory` copies a copy-permitted item
  and MOVES one without — the original leaves the object — so a
  no-copy item refuses "NO COPY PERM" and sends nothing; a zero
  mask refuses too, unknown is not permission.
- The wire: `Messages.moveTaskInventory` (Low 288 — AgentData
  carries agent + session + destination folder, InventoryData
  the object's local id + the task item's id; the id was already
  in the vendored `Wire.kt`, the builder was not, so a SEAM
  divergence is owed — Messages blob
  `168ad17125711ba49aa834a9c7b61e5b0024d9c6`) +
  `RegionConnect.copyTaskItem` (reliable, false when not
  CONNECTED).
- The activity's `copyTaskContentsItem`: destination is the
  inventory root the skeleton names ("NO INVENTORY" without
  one), the local id resolves from the live snapshot at tap
  time ("OBJECT GONE" when it left), and on a successful send
  the arm drops and the status reads "COPIED <name>" — the grid
  sends no acknowledgement for MoveTaskInventory, so the line
  names the request, never a confirmed arrival; the copied item
  arrives through the ordinary inventory update path.

## Verify

Harness section 253 (5 checks, 3406 total). Verify one run:
exit 0, "M2 verify OK", all five section-253 PASS lines in the
output; 3401 + 5 = 3406 by grep -c 'check("'.

## What is NOT here

- A destination-folder picker landed as step 200
  (docs/M6-TASK-COPY-DESTINATION.md): an armed tap picks the
  item and opens the COPY TO picker, root included.
- Moving a no-copy item out of your own object: refused by
  design above — a move arm would need its own confirm shape.
- The Asset Blacklist, per-account and persisted, only if Joe
  wants it (step-150 doc).
