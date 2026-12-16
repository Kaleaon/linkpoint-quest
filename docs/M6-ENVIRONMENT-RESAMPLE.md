# M6 step 399 — environment resample

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 398 named the environment resample next: the
sample was applied once per fetch, so the sun/moon
froze at connect time while the water waves and
sky dome (steps 397-398) drew that frozen sample.
The survey found the trunk piece whole, nothing to
invent:

- The trunk (android-seed snapshot, same provenance
  caveat as steps 394-398: single import commit
  `df950a1`, upstream drift unverified) keeps the
  day cycle in its session and re-samples it in
  `WorldRenderer.syncEnvironment`: throttled to
  once per 1_000_000_000 ns (1 Hz), sampled at
  wall-clock `System.currentTimeMillis() / 1000.0`,
  water height read from the region, never the
  sample. The cadence and time base are the
  trunk's, pinned as-is.
- The Quest shell dropped the cycle:
  `EnvironmentFetch` parsed the `RegionEnvironment`,
  sampled it once, and returned only the
  `WorldEnvironment`. The vendored
  `RegionEnvironment.sample` is pure over the
  retained cycle, so keeping it is the whole fix —
  no protocol, no constants invented.
- Where the resample hooks in is a shell decision,
  recorded as such: the trunk resamples in its
  renderer sync; here the session resamples in
  `snapshot()` (pulled once per frame), and the
  world sync's existing content change-check
  notices the moved sample on its next run (its
  500 ms throttle bounds the visible lag). The
  throttle clock is monotonic nanos, so a
  wall-clock jump cannot spin the resample; a
  non-finite wall reading never resamples.

## What landed

- Pure `EnvironmentResampler`
  (`quest/session/EnvironmentResample.kt`): the
  retained cycle + RegionHandshake water height,
  `current(nowSeconds, nowNanos)` re-sampling at
  the trunk's 1 Hz, refusing non-finite clocks,
  holding under a backwards monotonic clock.
- `EnvironmentFetch.fetchResampler` beside the
  existing `fetch` (one shared `fetchCycle`): null
  exactly when `fetch` is. `RegionConnect` now
  applies the resampler, so the connect path keeps
  the cycle.
- `ViewerSession.applyEnvironment(resampler)`:
  the standing sample applies at once, `snapshot()`
  re-samples under injected clocks (wall seconds +
  monotonic nanos, harness-settable). A hand-built
  `applyEnvironment(env)` clears the resampler —
  no cycle, no resample. The resampler stands
  across `clearWorld` with the environment until
  the new region's fetch replaces it (the existing
  environment rule) and drops on `disconnect`.
- Harness section 453
  (`tools/ProbeHarnessEnvironmentResample.kt`),
  12 checks: throttle pin, hold/resample/restamp,
  sun movement over a two-keyframe cycle,
  non-finite/backwards clocks, fetch retention,
  session snapshot/clearWorld/disconnect rules.

## Still owed

- First run on a Quest (everything here is
  UNVERIFIED-ON-DEVICE).
- PBR shader chunk or media playback next.

## Landing

Step landed Dec 16, 2026: remote
b8ef460e91f482d4bf72861b807d671990d3a08e, tree
3a41871208608294a2515ef40ef4a6952665747d verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: exit 0, "M2 verify OK", harness
section 453 (12 checks), 5407 total.
UNVERIFIED-ON-DEVICE.
