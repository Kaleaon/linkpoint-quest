# M6 step 200 — destination-folder picker for copying a contents item

Dec 10, 2026 (remote e8f21f12028a160a111218f3ef32cd42e8b142ed).
Step 199 copied a contents item straight to the
inventory root; its doc named the missing piece — a
destination-folder picker, so a landmark lands in Landmarks
instead of the root plus a move. Now the picker is here. Still
UNVERIFIED-ON-DEVICE: first run on a Quest.

## What landed

- An armed row tap now picks instead of sending:
  `taskCopyPick` (`VrTaskInventory.kt`) gates the tap — a
  no-copy item refuses "NO COPY PERM" and a missing inventory
  root refuses "NO INVENTORY", both on the contents view's own
  line, both before any picker opens, the arm standing either
  way (step 199's refusal shape; the perm gate first, because
  it is the safety rule). A copyable item becomes the pick and
  the picker opens.
- The picker is the inventory COPY picker's shape reused, not
  a second one: `MoveFolderPanelState` +
  `renderMoveFolderPanelPixels` + `MoveFolderPanelLayout`,
  title "COPY TO", nine rows a page, PREV/NEXT paging, as a
  sub-view over the contents view — BACK returns to the
  contents with the arm and the pick standing.
  `taskCopyFolders` is the inventory copy list
  (`copyFolders`) unchanged: every folder the shell knows and
  the root itself, reading "INVENTORY", so the destination
  step 199 always used stays one tap and nothing is excluded
  (a task item sits in no inventory folder).
- A folder tap sends through `sendTaskContentsCopy`: the pick
  re-resolves against the live contents list by item id first
  ("ITEM GONE" if it left, "NO COPY PERM" if a refresh took
  the COPY bit — the send never rides the pick-time snapshot,
  because `MoveTaskInventory` would move a no-copy original),
  the object's local id resolves from the live snapshot
  ("OBJECT GONE"), and `RegionConnect.copyTaskItem` sends to
  the tapped folder. Every refusal rides the picker's own
  status line and leaves the picker open with arm and pick
  standing — the inventory pickers' rule; BACK is how the
  wearer abandons it. On a successful send the picker closes,
  the pick clears, the arm drops, and the contents line reads
  "COPIED <name>" — the grid sends no acknowledgement, so the
  line names the request, never a confirmed arrival.
- Picker state clears wherever the arm does — contents open
  and close — and on a fresh login (the arm clears there now
  too; it previously survived a login switch behind the closed
  contents view). Closing the chat panel closes the picker
  with the other folder pickers, arm and pick standing
  underneath.
- No new wire and no trunk change: `copyTaskItem` already
  took the destination folder id, so no SEAM entry is owed.

## Verify

Harness section 254 (5 checks, 3411 total): the pick gate
(copyable/no-copy × root/no-root, perm first), the folder
list including the root as "INVENTORY", nine-row paging
clamped at both ends, the "COPY TO" render over its rows, and
the chosen (non-root) folder riding the `MoveTaskInventory`
wire. Verify two attempts: the first failed exactly one
check, the paging check's folder ids overflowing
dialogId's two-digit suffix (ids fixed, no behaviour
change); the second exit 0, "M2 verify OK", all five
section-254 PASS lines in the output; 3406 + 5 = 3411 by
grep -c 'check("'.

## What is NOT here

- Moving a no-copy item out of your own object: still refused
  by design (step 199) — a move arm would need its own
  confirm shape.
- A picked-row mark on the contents view after BACK from the
  picker: the arm and pick stand, but the row does not read
  "(COPY?)" the way the inventory row does; tapping any row
  re-picks and reopens the picker, so nothing is stuck.
- The Asset Blacklist, per-account and persisted, only if Joe
  wants it (step-150 doc).
