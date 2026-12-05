# Session — M2 CrossedRegion auto re-enter (Dec 4, 2026)

Seventeenth work run of the `linkpoint-quest-work` job.
Eleventh M2 step: the region crossing — `CrossedRegion` →
fresh `RegionConnect.connect` on the neighbour. LANDED on main.

## How this run started

- No execution-risk flag on this run's first exec — the work
  proceeded per the standing pattern (flag absent ⇒ work;
  flag present ⇒ stop).
- Remote head at run start: `e1afd8b047` (the M2 caps
  environment fetch landing, tree `62a3bf3d`, unchanged since
  the last run). Working tree clean. Disk 52 GB free, below
  the 55 GB floor — source-only work, no downloads.
- The trunk moved since the last run (main is now
  `8b9d7f38`); the region-connect discipline is still pinned
  at head `e5839404` (blob `7c1d7396…`, verified this run
  against the tree — see Transport notes), and no vendored
  file changed, so nothing was re-vendored.

## What landed

- `ViewerSession.clearWorld()` (`quest/session/`): forgets
  the old region's objects (the store is cleared) while the
  session stays CONNECTED and the environment stands until
  the new region's fetch replaces it — the trunk's
  `enterSimulator` clears the scene before the new circuit
  starts, and its `startCaps` re-fetches the environment
  after the handshake.
- `RegionConnect` re-enter (`quest/session/RegionConnect.kt`,
  the trunk's `onMessage` → `enterSimulator` discipline,
  head `e5839404`): a `CrossedRegion` received while
  CONNECTED is recorded as `pendingCrossing` (now the *last*
  crossing announced — a fresh `connect` no longer clears
  it), counted in `crossingCount`, queued, and followed by a
  single re-enter job (`reenterLoop`) on the connect scope:
  the old region's objects are forgotten, the old circuit is
  closed, and `connect` runs on the neighbour with the same
  session / agent / circuit code, the crossing's ip / port /
  seed capability, and the crossing's position as the starting
  camera position (the trunk's `enterSimulator
  (initialPosition)`). The loop then re-checks the queue, so a
  crossing that arrived while the handshake was in flight is
  followed once the region is CONNECTED — the trunk's
  `switchLock` serializes the same way. A failed re-enter ends
  the connection (state FAILED, `lastCrossingError` carries the
  trunk's wording: "Crossing into the next region failed:
  …") with no circuit left behind. `disconnect()` cancels an
  in-flight re-enter first, so a disconnect never resurrects
  the connection — including the window between the loop's
  close and its next connect, where the state already reads
  DISCONNECTED.
- No child-circuit promotion: the Quest shell holds no
  neighbour circuits (the trunk promotes one when it already
  holds the neighbour) — every re-enter opens a fresh circuit.
  No fallback to the old region on a failed re-enter: unlike
  the trunk, the shell closes the old circuit before the new
  handshake, so there is no old circuit to go back to; the
  activity re-connects by logging in again. A crossing that
  arrives on a circuit already closing is dropped (its
  collector is gone) — the trunk drops it the same way when it
  cancels the old circuit's jobs.

## Contract

- The activity's status line follows crossings now (follow-up
  landed Dec 5, 2026 — see below): each re-enter reports its
  new region (or its failure) through `RegionConnect
  .onRegionChanged`, and the activity rewrites the flat status
  line from `regionChangeStatusText` and refreshes the form
  snapshot, so the VR panel follows too. Before that landing
  the line only reported the first connect.
- No terrain yet. No real grid login attempted yet; no circuit
  opened against a real simulator. Everything is
  UNVERIFIED-ON-DEVICE.

## Follow-up — the status line follows crossings (Dec 5, 2026)

- `RegionChange` (`quest/session/RegionConnect.kt`): what a
  followed crossing came back with — `Crossed(region,
  crossingCount)` when the re-enter lands on the neighbour,
  `Failed(reason)` when it fails and the connection is dead.
  The initial connect never reports here; the activity
  already handles its result directly.
- `regionChangeStatusText(avatarName, change)`: the status
  line in the activity's voice — "Logged in as … — crossed
  into <name> (region <handle>) — crossing N." A blank region
  name never invents one ("the next region"); a failed
  crossing says so and tells the wearer to log in again (no
  old region to fall back to).
- `RegionConnect.onRegionChanged`: an optional constructor
  callback, invoked from the re-enter loop on the connect
  scope on every landing and every failure. The activity
  passes a lambda that posts to the UI thread, rewrites
  `loginStatusView`, and refreshes the form snapshot — so the
  VR panel's status line follows the crossing too.
- Host-verified by ProbeHarness section 53 (7 checks, 909
  total): the text for a crossed / blank-named / failed
  region, one `Crossed` per re-enter with the new handle and
  the lifetime count (chained crossings report twice), one
  `Failed` with the trunk wording and no `Crossed` on a
  silent neighbour, and silence when no crossing arrives.

## Verification

`hidden_files/verify.sh`, exit 0, "M2 verify OK":

- Harness **323 checks, 0 failures** (was 317; +6 re-enter
  checks, all with real simulator bytes via the vendored
  `WireWriter` and the fake circuit). The re-enter checks
  encode the trunk's order: a crossing opens a second circuit
  to the neighbour's host / port with the same login token and
  the first idle update reports the crossing's position;
  the old region's objects are gone after the re-enter; a
  chained crossing on the new circuit re-enters again; a
  silent neighbour fails with the trunk's wording in
  `lastCrossingError` and no circuit left behind; a disconnect
  during the re-enter's handshake leaves the connection
  DISCONNECTED with no third circuit. The fake circuit now
  records host / port and answers one region handle per
  circuit, counting from the first circuit's 987654321 (the
  existing checks pin that value for the first connect).
- Android compile clean (activity + login + session sources
  against android.jar).
- NDK compile clean (real + stub).
- Host probe 5/5 stub + 4/4 real; host session 12/12 stub +
  14/14 real; host swapchain 17/17 stub + 18/18 real; host copy
  22/22 stub + 23/23 real; host frame 19/19 stub + 20/20 real.
- No SDK downloaded; disk 52 GB free (below the 55 GB floor)
  — source-only work. Gradle never invoked. Nothing has run
  on a Quest.

## Transport notes

- The trunk's `ViewerSession.kt` at the pinned head
  `e5839404` was re-fetched this run from
  `raw.githubusercontent.com` (the 241 KB file exceeds
  `gh.py`'s `GH_LIMIT`) and its SHA verified against the tree
  (`7c1d7396…` — matches the SEAM.md pin). The pinned file's
  `CrossedRegion` branches (UDP `onMessage` + caps
  EventQueue) and `enterSimulator` match the local
  android-seed copy's discipline exactly — the shell follows
  them, with the deviations listed above. The local
  android-seed copy itself is at a different revision (blob
  `04e23e03…`) and is not a pin source.

## Landing

Landed on main Dec 4, 2026 — the per-run landing record
(remote commit, tree, push gate) lives in the run's session
note under the goal's `hidden_files/`, not in this doc.

## Notes

- No execution-risk flag fired this run.
- Next M2 step: the zero-copy path (Filament on the XR
  session's Vulkan device), then VR panels for the login form.
  Then first run on a Quest.
- Open questions for Joe unchanged (batched, not pinged):
  eye-tracking toggle defaults, Quest Pro access for M3,
  mirror rotation vs own loop vs manual, distribution route.
