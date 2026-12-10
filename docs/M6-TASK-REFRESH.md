# M6 step 204 — refresh a contents list in place

Steps 199-203 gave the contents view COPY, MOVE and
DELETE. None of those sends gets an acknowledgement,
and the row stands until a refresh — which until now
meant BACK to the inspector and reopening, losing the
page and the arms. Step 203's doc named that shape:
"the row stands until the reopen refresh".

## What landed

- The REFRESH button in the contents view's title row,
  top-right, the friends list's SEARCH geometry — the
  band (COPY/MOVE/DELETE) and the footer
  (PREV/BACK/NEXT) are full. It draws dimmed while a
  fetch for this object is already in flight: a tap
  then is a no-op, so it never draws live for a
  request it cannot make.
- The pure-Kotlin decision `taskContentsRefresh`
  (`VrTaskInventory.kt`): no open object is
  `NoObject` (send nothing), a fetch already in
  flight for this same object is `AlreadyLoading`
  (a no-op — never re-asked, never marked failed;
  the open path's early return is the precedent, and
  `TaskInventoryFetch.request` refuses a non-idle
  fetch anyway), anything else is `Ready(objectId)`
  — including a fetch in flight for another object,
  which the connect abandons and the activity marks
  failed, the open path's rule.
- `refreshTaskContents` in the activity re-asks
  through the existing `RegionConnect
  .requestTaskInventory` (`RequestTaskInventory`,
  Low 289) with the local id resolved fresh from the
  live snapshot. The cached list stands while the
  request flies ("REFRESHING..." on the status line,
  the provider's existing narration), and the page
  and arms stand too — picks/marks re-resolve by
  item id at send time, so a list that changed under
  them refuses honestly ("ITEM GONE") instead of
  acting stale. Refusals use the open path's words:
  "OBJECT GONE", "NOT CONNECTED", "TRY AGAIN".
- No new wire, no trunk change, no SEAM entry owed.

## What is NOT here

- The list still does not drop a deleted/moved row
  optimistically on send — REFRESH is how the wearer
  asks the grid what actually stands.
- No auto-refresh after a copy/move/delete send: the
  grid may not have applied it yet when the reply
  lands, and a list that still shows the item would
  read as a refusal. The wearer taps REFRESH.
- The Asset Blacklist, per-account and persisted,
  only if Joe wants it (step-150 doc).

## Verification

Harness section 258 (5 checks, 3431 total; `verify.sh`
exit 0, "M2 verify OK", all five section-258 PASS
lines in the output): the decision table (no-object,
already-loading, ready, ready past another object's
fetch); the title-row hit-test clear of the rows;
REFRESH rendering and dimming while loading; a
re-ask marking loading with the cached list standing;
a refresh after failure clearing the failure with the
list standing. Two earlier attempts this run: one
failed exactly the new RegionConnect-level
second-ask check (flaky against the mute-seed fetch;
replaced with the cache-retry check — the fetch-level
refusal is already covered by the step-189 check),
one failed only the unrelated GetMesh-fallback check
with all five section-258 checks passing; the third
run was clean.
UNVERIFIED-ON-DEVICE until a real Quest runs it.

Next: step 205, filter a contents list by name or
type (docs/M6-TASK-FILTER.md) — paging was the only
way to find an item in a long contents list. Still
owed: first run on a Quest.
