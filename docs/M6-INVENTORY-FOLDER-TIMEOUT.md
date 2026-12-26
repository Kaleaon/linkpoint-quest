# M6 step 848 — inventory folder fetches get a clock

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire: nothing extra is sent —
an unanswered ask simply ends when its window runs out.

## Survey

Step 847's candidate, verified in code, and wider than
named: the inventory folder fetch
(`inventoryLoadingFolder`, steps 14 + 44's refetch) and
the three folder-picker fetches (`noticeAttachLoadingFolder`
step 62, `firstLifePictureLoadingFolder` step 100,
`profilePictureLoadingFolder` step 101) are the landmark
fetch's exact shape — same `fetchInventoryFolder` HTTP
post, same launch/catch/merge, LOADING... derived in the
pixels provider from the loading flag — and none carried
a timeout clock or a generation.

- Not wedged shut like the landmark picker (reopening a
  folder launches a fresh fetch; no loading guard refuses
  it), but the rows read LOADING... until the HTTP post
  gives up at 60 s, twice the record window, with no word
  why — and a failure that late writes COULD NOT LOAD over
  whatever the wearer did meanwhile in that folder.
- Worse: nothing named which fetch a completion belonged
  to, so a reply landing after a fresh login merged the
  old account's folder into the new one's inventory.
  `inventoryLoadingFolder` was not even cleared on a
  fresh login (the pickers' flags were).

All four are one coherent step: identical shape, one
shared status helper, the same tick.

## Fix

- `inventoryFolderStatusAfterTimeout` (VrInventory.kt):
  past the record window (step 845's
  `recordRequestExpired` — 30 s, backwards clock
  included) a blank line, or a stored loading narration,
  names the miss (`RECORD_STATUS_NO_ANSWER`, an error).
  Anything else stands: a give/copy/rename confirmation
  over a refetch, or a picker instruction, is never
  wiped — step 845's rule. A request still inside its
  window keeps its line.
- The activity carries a clock + generation per surface
  (`inventoryFetchRequestedAtMs` / `…FetchGeneration`,
  and the notice-attach / first-life / profile-picture
  pairs), set when a fetch launches (inventory open and
  refetch share the pair, as they share the loading
  flag), cleared on landing/failure, on a fresh login,
  and by the tick. The picker loading flags are volatile
  now, like the inventory's always was.
- `onRecordRequestTick` ages all four asks out whether
  or not the view is open — the covenant rule. The
  status line only rewrites while the expired folder is
  the open one. Expiry bumps the generation, so the
  late HTTP reply drops whole — it can neither clear a
  retry's loading flag, write a stale COULD NOT LOAD,
  nor merge into a later login. A fresh login clears
  all four loading flags and bumps all four generations
  for the same reason. Exit VR needs no clear: the
  merge is same-login, and the tick ages the ask out on
  re-enter.

## Verification

Harness section 902, 10 checks
(tools/ProbeHarnessInventoryFolderTimeout.kt): the
status helper's blank/loading narration vs confirmation,
inside-window, no-clock, and backwards clock, plus the
activity carrying the four clocks, the tick ageing all
four, the generations, and the fresh-login clear.
`verify.sh` compile list updated.

## Still owed

First run on a Quest: a slow folder fetch naming
NO ANSWER at 30 s instead of reading LOADING... to the
60 s give-up, in the inventory view and a picker.
Layer 2 / face social cues remain blocked on the
linkpoint-base gaze→LookAt surface. Next candidate:
the silent root/COF fetches (`loadInventoryRoot` /
`loadOutfit`) share the cross-login late-merge shape
with no loading flag at all — survey-verify.

## Landing

Step landed Dec 25, 2026: remote
579479633d5f593f48b0c0013a292aeb8a354302, tree
0e88b3198ac32942126d6c51895e244673a88ea8 verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: whole `verify.sh` run — section 902 all 10
PASS (9535 total), no flakes this run; Android
compile stage passed; native 127 expected (NDK
gone). UNVERIFIED-ON-DEVICE.
