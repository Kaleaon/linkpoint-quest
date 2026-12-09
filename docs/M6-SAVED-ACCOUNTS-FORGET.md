# M6 step 166 — forget one saved account from VR

Dec 9, 2026 (remote a02f6b9faf39f74ede1c691ff5cd7218f0570208). Step 165 kept five saved pairs and
filled the form from them, but it did not remove from the
list: a renamed avatar added a new row and the old one
lingered until the cap evicted it — five logins on five
renames and the account the wearer still used was the one
that fell off. This step is the named later chunk from that
doc: FORGET on the picker removes one saved account, with
the same two-tap arm the inventory view's DELETE has carried
since step 38, so a slip of the hand can never forget the
wrong account. Still UNVERIFIED-ON-DEVICE: first run on a
Quest.

## What landed

- The pure-Kotlin forget arm
  (`quest/xr/VrSavedAccountsForget.kt` new):
  `SavedAccountsForgetTap` (`NotArmed` / `FirstTap` /
  `Confirm`) + `SavedAccountsForget` (`armed` / `pending`,
  `EMPTY`, `toggleArmed` / `disarm` / `clearPending` /
  `tap`). FORGET latches the arm — or drops it, the pending
  mark going with it either way, so a re-arm never carries
  a stale confirm. A tap while disarmed is not a forget tap
  at all — the activity fills the form instead. The first
  tap on an account marks it pending; the second tap on the
  same account confirms; a tap on a different account
  re-targets the pending mark. The confirm is by account
  identity — the grid exactly, the name case-insensitively,
  the step-165 list rule — never by row index, so a
  re-login between the two taps (which reorders the list)
  never forgets the wrong one, and two accounts sharing a
  name on different grids are distinct forgets.
- The removal (`quest/xr/VrSavedAccounts.kt`):
  `savedAccountsWithout` drops the pair whose grid matches
  exactly and whose name matches case-insensitively, the
  rest keeping their order; a pair that is not on the list
  is a no-op, never a crash. The file's own header now
  points at this step instead of calling forgetting a later
  chunk.
- The picker view (`quest/xr/VrSavedAccountsPanel.kt`):
  `SavedAccountsHit.Forget` + `SavedAccountsPanelLayout
  .forgetButton` — bottom row, right of BACK, the inventory
  DELETE button's slot (0.7188, 0.7656, 0.2344, 0.0859), so
  the hand finds it where the inventory view's DELETE
  already lives, without moving anything it already knows.
  The hit test checks FORGET before the rows, so a footer
  tap is never read as a row. `savedAccountRowLabel` draws
  the pending row as "NAME @ GRID (FORGET?)". The footer
  button draws lit (the hover fill) while the arm is
  latched, unlit otherwise. The status line, blank in step
  165, now carries the arm: "FORGET ARMED — TAP AN
  ACCOUNT" on arming, "TAP AGAIN TO FORGET <name>" on the
  first tap, "FORGOT <name>" on the confirm, blank again on
  disarm.
- The activity's wiring (`QuestVrActivity.kt`):
  `savedAccountsForget` (volatile — one immutable swap
  carries the whole arm) + `accountsStatus` /
  `accountsStatusError` beside the capture view's, read
  into the picker's state each frame, so a latched FORGET
  and its pending row draw the same frame the tap lands.
  The picker dispatch: FORGET toggles the arm; a row tap
  runs the arm — disarmed fills the form as before (and
  closes the picker, disarming with it), first tap sets the
  pending status, confirm drops the pair from the list and
  saves the store at once, disarms, and reads "FORGOT
  <name>" while the picker stays open (the wearer may
  forget more than one); BACK clears a pending mark first
  and only closes the picker when nothing is pending, so
  leaving never carries a live confirm into the next open.
  The picker opens disarmed with a blank status, and the
  arm disarms on picker close, on Exit VR teardown, on a
  fresh panel, and on a fresh login — the capture view's
  reset sites, extended. Forgetting is local-only: no grid
  send, no trunk change, no wire. The step-164 prefill
  follows the list — a forgotten pair is no longer the last
  login, so the form opens on the next login's pair, or
  blank when the list is empty.
- No SEAM entry is owed — no trunk file changed, no new
  wire, no port: the saved list is the login request's own
  grid key + username, and forgetting is a local drop plus
  a store write.

## What is NOT here

- Forgetting every saved account at once (no "forget all"
  — each pair is its own two taps, so a bulk wipe can never
  happen by accident; a clear-all is a named later chunk
  if Joe wants it).
- The password, ever — unchanged from step 165: forgetting
  removes the grid + name pair, and there was never a
  password in the store to remove.
- First run on a Quest.

## Verification

ProbeHarness section 220 (16 checks, harness 2997
total): the arm starting disarmed with a tap while
disarmed not a forget tap; FORGET latching and a second
FORGET dropping the arm with the pending mark; a first
tap marking the account pending; a second tap on the same
account confirming; a tap on a different account
re-targeting the pending mark; the confirm by account
identity — a different-case name still confirming;
clearPending clearing only the pending mark with the arm
standing; disarm dropping the arm and the pending mark;
savedAccountsWithout dropping the matching pair and
keeping the order of the rest; the match case-insensitive
on the name and exact on the grid; a no-op for a pair not
on the list; forgetting the middle account leaving the
list shrunk and in order; the picker hit test mapping
FORGET (and BACK and the rows still mapping); the pending
row reading " (FORGET?)" and the other rows plain; the
render drawing FORGET lit while armed and unlit while
disarmed; the render drawing the status line only while a
status stands.
