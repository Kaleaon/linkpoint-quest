# Session — M2 region connect (Dec 4, 2026)

Thirteenth work run of the `linkpoint-quest-work` job (the
fourteenth scheduled run; the ~05:43 run was blocked on the
execution-risk flag). Ninth M2 step: the region connect — login
reply → region handshake → `Circuit` → live `Received` flow
into the session. LANDED on main.

## How this run started

- No execution-risk flag on this run's first exec — the work
  proceeded per the standing pattern (flag absent ⇒ work;
  flag present ⇒ stop).
- Remote head at run start: `6e44e006` (the M2 session-feed
  landing, tree `53ac9ca3`, unchanged since the last run).
  Working tree clean. Disk 52 GB free, below the 55 GB floor —
  source-only work, no downloads.

## What landed

- Shell-owned `RegionConnect.kt` (`quest/session/`): the
  trunk's `enterSimulator` discipline (`Linkpoint-Android`
  `core/.../ViewerSession.kt`, head `e5839404` — read-only
  reference, NOT vendored; see docs/SEAM.md): subscribe to the
  circuit's messages UNDISPATCHED before sending anything, then
  `UseCircuitCode` → `CompleteAgentMovement` → idle
  `AgentUpdate`, and wait for `AgentMovementComplete` (30 s,
  the trunk's `handshakeTimeoutMs`). A `RegionHandshake` is
  answered with `RegionHandshakeReply` + `AgentThrottle`; on
  movement complete the connect sends another `AgentUpdate`
  plus `AgentWearablesRequest` and starts the heartbeat loop
  (idle `AgentUpdate` every second, following our avatar's
  position from the store so the simulator streams the objects
  around us) and the watchdog (5 s checks, 60 s of silence ends
  the session — the trunk's `watchdog`).
- `onMessage` follows the trunk: object messages go to the
  session (`store.process`, unknown ids requested in full via
  `RequestMultipleObjects`, chunked at 255); everything else is
  decoded with the vendored `Messages.parse`. `CrossedRegion`
  is recorded as `pendingCrossing` (the auto re-enter is the
  next chunk — this step never teleports on its own); anything
  else is ignored. State machine
  `IDLE → CONNECTING → CONNECTED | FAILED`, `DISCONNECTED` on
  `disconnect()` (idempotent; a connect still awaiting its
  handshake times out bounded, never claims CONNECTED after a
  disconnect). The circuit code / session id are session tokens,
  never logged, never in a status string.
- `RegionCircuit` seam + `CircuitRegionAdapter`: the vendored
  trunk `Circuit` behind a small interface, so the harness
  drives a fake circuit with scripted simulator replies — the
  handshake is testable without a simulator or a socket.
- Login binding: `CoreLoginResult.LoggedIn` now carries
  `LoginRegionFacts` (sim host/port, circuit code, seed
  capability, session id) mapped by `TrunkCoreLogin` from the
  vendored `LoginResult`; `RegionFacts.fromLogin` parses the
  UUIDs (null on a bad id — the activity reports "no region"
  instead of connecting blind).
- Activity wiring: login success creates the `ViewerSession`
  and opens the region connect on a new IO scope; the status
  line reports "connecting…", then "connected to <region>" or
  the failure reason. A second login disconnects the old
  circuit first; `onDestroy` disconnects and cancels the scope.
- Docs: new `docs/M2-REGION-CONNECT.md`; SCOPE.md region-connect
  box checked (caps environment fetch + CrossedRegion re-enter
  added as the next boxes); SEAM.md region-connect section
  pinning the trunk reference (head `e5839404`, blob
  `7c1d7396…`, 241,083 bytes).

## Contract

- No caps environment fetch yet — the seed capability is
  carried in `RegionFacts` for it; the scene still draws the
  sky until the circuit delivers objects (and the environment
  until the fetch lands).
- No CrossedRegion auto re-enter yet — the crossing is recorded
  in `pendingCrossing` for the next chunk.
- No real grid login attempted yet; no circuit opened against a
  real simulator. Everything is UNVERIFIED-ON-DEVICE.

## Verification

`hidden_files/verify.sh`, exit 0, "M2 verify OK" (two
test-expectation fixes — see below):

- Harness **299 checks, 0 failures** (was 279; +20 connect
  checks, all with real simulator bytes via the vendored
  `WireWriter` and the fake circuit). The connect checks encode
  the trunk's order: UseCircuitCode first with the login token,
  CompleteAgentMovement with the token, idle AgentUpdate,
  handshake answered with reply + throttle, movement complete
  records the region (name / handle / position / lookAt),
  wearables requested after movement, live ObjectUpdate lands
  in the session, cached/terse announcements request full,
  CrossedRegion recorded, 0.2 s timeout fails with the trunk's
  wording, handshake-without-movement does not complete,
  disconnect idempotent, reconnect on a fresh circuit, double
  connect refused, watchdog ends a silent session, the update
  loop ticks, unknown messages ignored, the camera follows our
  avatar.
- Android compile clean (activity + login + session sources
  against android.jar).
- NDK compile clean (real + stub).
- Host probe 5/5 stub + 4/4 real; host session 12/12 stub +
  14/14 real; host swapchain 17/17 stub + 18/18 real; host copy
  22/22 stub + 23/23 real; host frame 19/19 stub + 20/20 real.
- No SDK downloaded; disk 52 GB free (below the 55 GB floor)
  — source-only work. Gradle never invoked. Nothing has run
  on a Quest.

## Verification fixes

- The "sends AgentWearablesRequest after movement complete"
  check failed twice under load (Dec 5, 2026): `connect()`
  returns as soon as the movement deferred completes, and the
  wearables request was sent after `complete()` in the same
  handler — so the caller could observe Connected before the
  request was on the wire. The handler now sends the idle
  AgentUpdate + the wearables request BEFORE completing the
  deferred (same once-only guard, `isCompleted == false`);
  Connected now guarantees the request is sent. Production
  fix, evidenced by the existing check.
- The "CompleteAgentMovement second" check asserted an exact
  sent index, but the fake answers UseCircuitCode on another
  thread, so the handshake reply can interleave before the
  movement send — the check now asserts presence + body +
  order-before-wearables, which is the real contract.
- The "follows our avatar" check fed the avatar with the login
  reply's agent id (`1111…`) while the session's agent id is
  the feed session's (`2222…`), so `ownAvatar()` was rightly
  null — the check now uses the session's id, and polls (bounded
  2 s) for the loop tick instead of one fixed delay. The
  fake's `sent` list is now synchronized (cross-thread
  visibility). Neither fix touched production code.
- Count note: the harness prints the PASSED count, not the
  total — "297 checks, 2 failures" on the first run of this
  step meant 297 passed of 299 total, and the final run is
  299 passed, 0 failures. (The same misreading sat in the
  session-feed note's 278/279 paragraph.)

## Transport notes

- `fetch_trunk.py` cannot fetch the trunk's `ViewerSession.kt`
  (241 KB): `gh.py` truncates printed JSON to `GH_LIMIT`
  (100000 chars) and the base64 of that file exceeds it. The
  file came from `raw.githubusercontent.com` (no auth) through
  the egress proxy instead, its SHA verified against the tree
  by `git hash-object` (`7c1d7396…` — matches). A failed fetch
  is a transport failure, not evidence the file changed; retry,
  do not re-pin. Noted in SEAM.md.
- `gh.py` itself was steady this run (no 401 flaps); the trunk
  head is still `e5839404`, unchanged since the session-feed
  vendoring.
- The verify re-run took ~12 min (vs ~90 s before) — the NDK
  stage was slow under shared-CPU contention; no failure,
  just slow.

## Landing

Landed on main Dec 4, 2026 (remote commit `f2c49592`,
tree `5897de3f`, parent `6e44e006` — verified after landing:
tree == local tree, new files present in the remote tree).
The per-run landing record (push gate, entry counts, timings)
lives in the run's session note under the goal's
`hidden_files/`, not in this doc.

## Notes

- No execution-risk flag fired this run.
- Next M2 step: the caps environment fetch (seed capability →
  environment sample into `ViewerSession.applyEnvironment`),
  then the CrossedRegion auto re-enter. Then terrain.
- Open questions for Joe unchanged (batched, not pinged):
  eye-tracking toggle defaults, Quest Pro access for M3,
  mirror rotation vs own loop vs manual, distribution route.
