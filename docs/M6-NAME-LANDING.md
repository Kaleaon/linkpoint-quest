# M6 step 852 — a name landing belongs to its circuit

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire: nothing extra is sent — a
stale completion simply drops instead of landing.

## Survey

Step 851's candidate: the other scope-launched landings in
`RegionConnect` judging only state — presence display-name
resolve and group-name marks.

- Presence resolve (`resolveDisplayNames`) verified real.
  The GetDisplayNames fetch blocks in HTTP; a crossing /
  teleport re-enter closes the circuit and clears the
  per-region `DisplayNameCache` inside the same
  `RegionConnect` instance, and the returning merge then
  re-stood the old region's names in the new region's
  cache — where a held name also blocks re-resolving, so
  the cache's per-region promise was broken in both
  directions. Worse, the legacy fallback after the fetch
  judged only `state == CONNECTED`, which the new region
  already satisfies: it legacy-marked the old region's
  presence ids on the new region and sent the
  UUIDNameRequest there. An answered mark names the same
  resident, but an unanswered one is never re-asked, so
  that resident plates "Resident" for the whole stay on a
  region offering no GetDisplayNames.
- Group-name marks (`requestGroupNames`) surveyed safe:
  mark and send are synchronous on the standing circuit,
  and the reply merge only fills ids still marked, which
  `clear()` resets — a reply after a re-enter merges
  nothing (harness-pinned).
- The group-members caps fetch is the fresh-login twin:
  its activity landing judged nothing, so a fetch blocked
  in HTTP across a re-login (which replaces the connect
  and clears the member lists and asked marks) re-stood
  the old login's list, un-marked the new login's ask on
  failure, or wrote COULD NOT LOAD over its status.

## Fix

- `resolveDisplayNames` captures the circuit epoch
  (step 851) at entry and judges both landings through
  `circuitLandingStands`: the cache merge (via a new
  `stands` predicate on `DisplayNameCache.lookup`, judged
  after the fetch, before the merge; the asked mark is
  not unwound, since `clear()` already reset it and
  removing ids could erase the new region's own mark) and
  the legacy mark + send.
- The group-members landing drops whole when the connect
  it fetched through is no longer the activity's. A
  same-instance re-enter keeps the connect, and a group's
  list is the same answer on either region.

## Verify

Harness section 906 (`tools/ProbeHarnessNameLanding.kt`),
10 checks: standing merge, stale merge dropped whole,
re-askable after clear, default predicate keeps old
callers merging, group/legacy replies after clear merge
nothing, epoch captured and judged before merge and
legacy mark, group-name ask stays synchronous, members
landing judged before its writes. Whole `verify.sh`
results and remote shas in the session note.
UNVERIFIED-ON-DEVICE.

## Next

First Quest run: cross a region boundary with residents
still resolving — the new region's plates should resolve
its own residents, with no inherited marks. Candidate:
other activity landings of blocking fetches judging
neither connect identity nor generation (notecard/script
text, region-handle lookup) — survey-verify.

## Landing

Step landed Dec 25, 2026: remote
afa1e37c026c45994bf3a73c0fe40138d798ea68, tree
d20fd02b0a284860cbf83312a8375a9758d2c6c7 verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: whole `verify.sh` run — harness rerun from
compiled classes PASS 9575 / FAIL 0 (section 906 all
10); Android compile stage passed; native 127 expected
(NDK gone). UNVERIFIED-ON-DEVICE.
