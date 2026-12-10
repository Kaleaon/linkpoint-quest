# M6 step 202 — move a no-copy contents item out of the object

Steps 199–201 named this in "What is NOT here": moving a
no-copy item out of your own object was refused by design —
the COPY arm gates on the COPY bit because
`MoveTaskInventory` copies a copy-permitted item and MOVES
one without, and a move arm needed its own confirm shape.
Until now a no-copy landmark, gesture or wearable inside an
object could not be taken out at all: COPY refused it, and
nothing else offered.

## What landed

- The MOVE arm in the contents view's free band, beside COPY
  (the band now carries both, COPY left, MOVE right, same
  width). The two arms are a radio: arming one disarms the
  other and drops its pick, so a row tap is never both a
  copy and a move. While MOVE is armed a row draws bright
  exactly while it may be moved, and the status line reads
  "TAP AN ITEM TO MOVE OUT" — the consequence named before
  any row is tapped.
- `canMoveTaskItem(item)` in `VrTaskInventory.kt`: a known
  owner mask (non-zero) without the COPY bit — the copy
  gate's exact complement, never an overlap. A copyable
  item under MOVE refuses "USE COPY" (the send would copy
  and leave the original standing while the status claimed
  a move); a zero mask refuses "NO MOVE PERM" (unknown is
  not permission, the copy gate's rule — the shell cannot
  tell a no-copy item from an unreported one, so it sends
  neither way).
- `taskMovePick(item, inventoryRootId)`: the permission
  gates first, then the inventory root — `taskCopyPick`'s
  order. Only a movable item with a root standing is
  picked; every refusal rides the contents view's own line
  with the arm standing, before any picker opens.
- The confirm shape is the shared destination-folder picker
  (step 200), titled "MOVE TO" while a move pick stands,
  its status reading "LEAVES THE OBJECT - PICK FOLDER".
  BACK returns to the contents with arm and pick standing;
  the picked row reads " (MOVE?)" (`isTaskMovePending`,
  keyed on the item id, after any " (PLAYING)"), and
  disarming MOVE drops the pick so the mark never outlives
  the arm.
- `RegionConnect.moveTaskItem(folderId, localId, itemId)`:
  the same reliable `MoveTaskInventory` (Low 288)
  `copyTaskItem` sends — the grid decides copy vs move by
  the item's copy permission, and the caller's gate is what
  makes this path the deliberate move. The send re-resolves
  the pick against the live contents list by item id first:
  "ITEM GONE", a mask that stopped being movable
  ("USE COPY" / "NO MOVE PERM" — a COPY bit gained since
  the pick would copy, not move), "OBJECT GONE" and
  "NOT CONNECTED" all refuse on the picker's line with the
  picker staying open. On a successful send the picker
  closes, arm and pick drop, and the contents line reads
  "MOVED <name>" — naming the request, never a confirmed
  arrival; the grid sends no acknowledgement. The item
  arrives through the ordinary inventory update path, and
  the contents list refreshes on reopen, the copy's shape.
- Arm and pick clear on contents open / close and on a
  fresh login, the COPY arm's discipline; closing the panel
  closes the picker with arm and pick standing underneath.

No new wire, no trunk file changed, so no SEAM entry is
owed: `Messages.moveTaskInventory` landed at step 199.

## What is NOT here

- Deleting a contents item outright landed as step 203
  (docs/M6-TASK-DELETE.md).
- The contents list does not drop the moved row on send:
  the grid sends no acknowledgement, so the row stands
  until the reopen refresh — removing it locally would
  claim an arrival the shell never saw.
- The Asset Blacklist, per-account and persisted, only if
  Joe wants it (step-150 doc).

## Verification

Harness section 256 (6 checks, 3421 total; `verify.sh`
exit 0, "M2 verify OK", all six section-256 PASS lines in
the output): the movable-mask table
(known no-copy only — copyable, all-bits and zero masks
refuse); the pick gates in order (perm before inventory,
copyable as USE COPY even with no root); the status words
(MOVED named and blank-named, USE COPY, NO MOVE PERM); the
picked-row mark (item-id keyed, blank name included); the
panel hit-test (COPY and MOVE disjoint, centres hit) and
the armed render differing from unarmed; and the wire
(`moveTaskItem` sends the chosen folder, not the root, on
`MoveTaskInventory`). UNVERIFIED-ON-DEVICE until a real
Quest runs it.

Next: deleting a contents item outright landed as step
203 (docs/M6-TASK-DELETE.md); unlisted otherwise — the
next genuinely workable M6 piece is the next run's call.
Still owed: first run on a Quest.
