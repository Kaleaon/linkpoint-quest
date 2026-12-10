# M6 step 203 — delete a contents item outright

Step 202 named this in "What is NOT here": deleting a
contents item outright — no arm removed an item from
the object without taking it into inventory. COPY
(step 199) and MOVE (step 202) both take the item
out into the wearer's inventory; a script or notecard
the wearer simply wants gone from their own object
had no route.

## What landed

- The DELETE arm in the contents view's band, now
  thirds — COPY / MOVE / DELETE, same y and height,
  0.02 gaps. The three arms are a radio: arming one
  disarms the others and drops their picks/marks, so
  a row tap is never both a copy, a move and a
  delete. While DELETE is armed every row draws
  bright and the status line reads "TAP AN ITEM TO
  DELETE IT" — the consequence named before any row
  is tapped.
- The confirm shape is the inventory delete's two-tap
  mark (step 38): `taskDeleteTap(item,
  pendingDeleteId)` in `VrTaskInventory.kt` — a first
  tap (or a tap on a different row) only marks the
  row " (DELETE?)" (`isTaskDeletePending`, keyed on
  the item id, after any " (PLAYING)") and the status
  reads "TAP AGAIN TO DELETE <name>"; a second tap
  on the marked row confirms. Deleting has no undo,
  so one tap never sends. Disarming DELETE drops the
  mark, so it never outlives the arm.
- No item-perm gate: whether the wearer may empty
  this object is the object's modify permission,
  which the grid enforces — the flat viewer's
  contents delete sends ungated the same way, and an
  item's own masks govern what its next owner may
  do, not whether its owner may remove it. (The
  COPY/MOVE gates exist because that wire's meaning
  flips on the COPY bit; `RemoveTaskInventory`'s
  does not.)
- `RegionConnect.deleteTaskItem(localId, itemId)`:
  the reliable `RemoveTaskInventory` (Low 287) the
  vendored trunk already carries — the flat viewer's
  own builder, so no trunk file changed and no SEAM
  entry is owed. The confirming tap re-resolves the
  mark against the live contents list by item id
  first: "ITEM GONE" refuses and drops the mark
  (nothing left to confirm), "OBJECT GONE" and "NOT
  CONNECTED" refuse with arm and mark standing, so a
  retry is one more tap. On a successful send the
  mark clears, the arm drops, and the contents line
  reads "DELETED <name>" — naming the request, never
  a confirmed removal; the grid sends no
  acknowledgement, and the row stands until the
  reopen refresh, the move's shape.
- Arm and mark clear on contents open / close and on
  a fresh login, the COPY arm's discipline.

## What is NOT here

- The contents list does not drop the deleted row on
  send: the grid sends no acknowledgement, so the
  row stands until the reopen refresh — removing it
  locally would claim a removal the shell never saw
  (the flat viewer drops it optimistically; this
  shell keeps the copy/move honesty).
- No bulk delete: one item per arm-and-confirm.
- The Asset Blacklist, per-account and persisted,
  only if Joe wants it (step-150 doc).

## Verification

Harness section 257 (5 checks, 3426 total; `verify.sh`
exit 0, "M2 verify OK", all five section-257 PASS
lines in the output): the tap table (mark first,
confirm only on the marked row, a different row
re-targets); the pending mark (item-id keyed, blank
name included); the status words (confirm + deleted,
named and blank-named); the panel hit-test (COPY /
MOVE / DELETE disjoint thirds, centres hit) and the
armed render differing from unarmed; and the wire
(`deleteTaskItem` sends the object local id + item id
on `RemoveTaskInventory`, nothing trailing).
UNVERIFIED-ON-DEVICE until a real Quest runs it.

Next: refreshing the list in place instead of BACK +
reopen lands as step 204 (docs/M6-TASK-REFRESH.md);
unlisted otherwise. Still owed: first run on a Quest.
