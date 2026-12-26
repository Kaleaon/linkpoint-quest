# M6 step 851 — a landing belongs to its circuit

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire: nothing extra is sent — a
stale completion simply drops instead of landing.

## Survey

Step 850's candidate: same-instance re-enter landings
inside `RegionConnect`. A crossing / teleport re-enter
closes the old circuit and reconnects on the neighbour
inside the same `RegionConnect` instance (a re-login, by
contrast, builds a fresh instance — step 850), so
`state == CONNECTED` cannot tell the old region's
blocking-HTTP completion from the new region's. Verified
in code:

- The caps / environment fetch (`fetchCapsAndEnvironment`)
  judged only the state after each blocking call.
  Cancelling the caps job with the circuit does not
  interrupt a blocking HTTP call, so a slow seed-capability
  fetch returns after the new region is already CONNECTED
  and overwrites its `capabilities`, mesh/texture/material
  fetchers, session hooks, and event queue with the old
  region's — then the environment sample lands the old
  region's sky the same way.
- The ObjectMedia fetch (`requestObjectMedia`) and media
  HEAD probe (`requestMediaHeadProbes`) launch on the
  connect scope, are not cancelled with the circuit, and
  judged only the state: a slow fetch applies the old
  region's media entries / plugin verdict to the new
  region's session. Worse, their failure branches marked
  the retry and bumped the counter on the new region's
  just-cleared tracker even when disconnected, so the new
  region inherited the old region's retry backoff.
- The media-navigate POST already carried a circuit epoch
  for exactly this shape (M6 step 406): captured at launch,
  bumped when the tracker clears, stale completions dropped
  whole. It was the precedent, applied to one of four
  landings.
- The own-name `resolveDisplayNames` launch the caps
  landing spawns was surveyed and left: it resolves the
  wearer's own id, and its legacy fallback sends on
  whatever circuit stands and marks that circuit's cache —
  a landing after a re-enter names the same resident on
  the new region, which is the answer the new region
  would ask for anyway.

## Fix

- `circuitLandingStands` (`session/CircuitLanding.kt`): a
  completion stands only while the epoch captured at
  launch is still the connect's epoch AND the connect is
  CONNECTED.
- The navigate epoch is generalized to one `circuitEpoch`,
  bumped in `closeCircuit()` — every re-enter teardown and
  disconnect moves it. Captured at launch and judged at
  all four landings: caps (before `capabilities` stands),
  environment (before `applyEnvironment`), ObjectMedia,
  and the head probe; the navigate POST judges the same
  epoch as before.
- A stale completion drops whole — no tracker mark, no
  counter — because the trackers were cleared with the old
  circuit and the new region must not inherit the old
  region's landed version or retry backoff.

## Verify

Harness section 905 (`tools/ProbeHarnessCircuitLanding.kt`),
10 checks: predicate truth table (same epoch/connected
stands; moved epoch drops though connected; disconnected
drops; both drop; epoch zero), the epoch bump inside
`closeCircuit`, and each landing judged before its marks
(ObjectMedia, head probe, caps before `capabilities`
stands, environment and navigate judged too). Whole
`verify.sh` results and remote shas in the session note.
UNVERIFIED-ON-DEVICE.

## Next

First Quest run: cross a region boundary while media is
still loading — the new region's caps, sky, and media
should be its own, with no inherited retry delay.
Candidate: other scope-launched landings in RegionConnect
that judge only state (display-name resolve for presence
ids, group-name marks) — survey-verify whether any can
land a wrong-region answer, not just a same-resident one.

## Landing

Step landed Dec 25, 2026: remote
6cef068e2efed6cc3e69e9d5cc100333a333b2b0, tree
6ab03bc27fe28407ecfeee9bad1f0e9209514b10 verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: whole `verify.sh` run — harness rerun from
compiled classes PASS 9565 / FAIL 0 (section 905 all
10); Android compile stage passed; native 127 expected
(NDK gone). UNVERIFIED-ON-DEVICE.
