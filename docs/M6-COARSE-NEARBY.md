# M6 step 28 — the whole-region radar from the coarse nearby feed

Landed Dec 6, 2026. Remote: (filled in by the docs follow-up commit).

## Why this step

The step-27 radar plotted only what the snapshot knows — the
residents inside 32 m — because the snapshot was the only
nearby list this shell had. Its doc's "Still owed" named the
gap: a whole-region radar waits on a nearby list beyond the
snapshot's 32 m, and the flat viewer gets it from the
session's coarse nearby feed, which this shell did not carry
yet. This step carries it.

## What landed

- New `app/linkpoint/quest/xr/VrCoarseNearby.kt` (pure Kotlin):
  `REGION_SIZE_M = 256f` (the region is 256 m square — the
  flat radar's plot); `CoarseNearbyEntry` (agent id, region X /
  Y in metres, Z in metres — the wire byte × 4, the coarse
  feed quantizes height — and the horizontal distance from
  our coarse slot); `CoarseYou` (our own slot, same units);
  `CoarseNearby` (the entries nearest first + our slot, or
  `EMPTY` with no usable slot); `coarseNearbyFor` (one
  `Incoming.CoarseLocations` into the list — our own slot
  by `youIndex`, every other resident with an id, skipping
  our own slot, any location without a parallel id, and any
  id that is our own; a location short of three bytes is
  skipped, never read past its end; no usable slot yields
  `EMPTY`, never a crash); `RadarRangeMode` (`NEARBY` /
  `REGION`); `coarseRadarPlotFor` (one dot per resident,
  nearest first, capped at `RADAR_MAX_DOTS`, the plot
  carrying our slot so the renderer can place the wearer's
  dot — names from the display-name cache, an unanswered id
  plotting dim and reading "Resident", never a UUID
  fragment).
- `RegionConnect`: the `onCoarseLocations` listener (the
  decoded `Incoming.CoarseLocations`, as the circuit
  delivers it — the vendored trunk already decoded
  `CoarseLocationUpdate`; no wire change, no new builder)
  + the dispatch arm in `onMessage`.
- `QuestVrActivity`: `lastCoarseNearby` (replaced wholesale
  per update, cleared with the session) + `radarRange`
  (NEARBY / REGION, reset with the session); the coarse
  listener drives the same GetDisplayNames lookup the
  presence listener drives, so a resident past the
  snapshot's 32 m still gets a name on the radar; the
  pixels provider and the click dispatch both compute the
  plot the same way, by mode — NEARBY from the presence +
  head position, REGION from the coarse list + the
  display-name cache — so the rows the hit-test reads are
  the rows the panel drew.
- `VrRadar.kt`: `RadarPlot` carries the mode + our slot's
  region X / Y (NEARBY dots stay offsets from the head,
  REGION dots are offsets from our coarse slot); the
  `RANGE` hit + button (under the list, between the rows
  and BACK — full list width, teal, reading the range the
  plot is in now, so a tap flips to the other one);
  `RadarPanelState.mode` (part of the state so the pixels
  cache re-renders on a mode flip); the renderer branches
  on the mode — NEARBY as before (rings, centre-relative
  dots, wearer at the centre), REGION the flat radar's
  mapping (absolute region coords on the 256 m square, x /
  256 across, y / 256 down from the top, no rings — the
  square IS the region, and a ring would claim a range it
  does not have; the wearer at their coarse slot's
  absolute spot, and only when the slot is known, never at
  a guessed corner before the first update). The header
  reads "N NEARBY" / "N IN REGION"; the empty hint reads
  "NO RESIDENTS NEARBY" / "NO RESIDENTS IN REGION".
- Host-verified by ProbeHarness section 82 (11 checks,
  harness 1354 total). Section 81 keeps the nearby-mode
  checks; one new check re-asserts its ring + centre
  behaviour so the mode branch cannot silently break it.

## How the two modes differ, honestly

- NEARBY is wearer-centred with a 32 m radius: the plot is
  the snapshot's residents around the head, the rings are
  half / full range, a resident past the range drops. The
  centre is always the wearer.
- REGION is the region square, absolute: the plot is the
  whole 256 m region, the wearer is a dot inside it wherever
  they stand, and every coarse entry plots (capped at 16
  dots, nearest first) — a resident at the far corner plots
  in the corner, never dropped for distance, because the
  flat radar drops nobody for distance either. The header
  counts everyone the feed lists.
- The coarse positions are quantized: X and Y are whole
  metres (the wire byte, as-is — the base's `applyCoarse`
  reads them the same way), Z is in 4 m steps. A dot sits
  on the metre the sim reported, never a finer one — the
  panel never claims sub-metre precision for a coarse dot.
- Distances are horizontal in both modes: the plot is
  top-down, so a resident on a sky platform reads by their
  ground distance, not their 3D distance. (The base's
  `applyCoarse` computes a 3D distance for its list; this
  model deliberately does not — its only consumer is the
  radar, and the radar is top-down. The row's metres are
  the same number the dot's place uses, never two numbers
  for one resident.)
- The coarse feed arrives periodically, not per frame: a
  resident who teleports across the region moves on the
  next update, not the next frame — the nearby plot is the
  live one, the region plot is the wide one. The doc says
  so on the panel nowhere; the behaviour is the feed's,
  and the panel never claims the region plot is live.
- Names resolve the same way in both modes (the
  display-name cache), but the coarse list can name
  residents the presence never sees — past 32 m — so the
  coarse listener asks the lookup for them itself. Until
  an answer comes back they read "Resident", dim, the same
  as an unresolved plate.

## Still owed

- First run on a Quest (the region plot against real
  residents across a real region, the RANGE flip under a
  live coarse feed, the wearer dot tracking a real walk
  across the square).
- The coarse feed's update rate on a live region is
  unmeasured here — the sim sends it periodically, and
  this shell does not ask for it faster. If Joe wants the
  region plot livelier, that is a protocol question (the
  flat viewer takes the same feed), not a panel one.
