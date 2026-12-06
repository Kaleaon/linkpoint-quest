# M6 event queue + TeleportFinish arrival — step 20 (Dec 6, 2026)

Step 20 landed Dec 6, 2026 (remote
5fc802744bcd743d1c7763f6b2aecfed435d6d80).

The event queue is running: once the caps land, the shell
long-polls the region's `EventQueueGet` capability, and a
TeleportFinish re-enters on the destination region — a
cross-region teleport now reconnects instead of asking for a
fresh login. The cross-region gap step 19 named is closed.

## What landed

- The pure-Kotlin `TeleportFinishFacts` + `parseTeleportFinish`
  (`app/linkpoint/quest/xr/VrEventQueue.kt`): the TeleportFinish
  event body's shape, the base's rule verbatim (linkpoint-base
  `ViewerSession.onEvent`, head `f251ca87`) — `Info` is a
  one-element list whose first entry is the map, or the map
  itself; `SimIP` is a 4-byte binary (dotted) or a string;
  `SimPort` is required; `SeedCapability` defaults to "";
  `CircuitCode` defaults to the current circuit's code;
  `RegionHandle` defaults to 0; `Location` / `LookAt` are read
  only when they are arrays of three numbers (the Second Life
  wiki's EventQueueGet shape — `LookAt: [real, real, real]`),
  and anything else reads as absent, with the region default
  (128 / 128 / 30, +Y) standing — so the new region's
  AgentMovementComplete is the authority for the position, never
  a guess. A body with no usable Info block parses to null, and
  the session stays exactly where it is. `toCrossedRegionFacts`
  is the crossing the re-enter loop follows.
- The region connect (`app/linkpoint/quest/session/RegionConnect.kt`):
  the event queue starts in `fetchCapsAndEnvironment` as soon as
  the caps land — BEFORE the environment fetch, so a region that
  offers no ExtEnvironment still brings its TeleportFinish
  arrivals back — and runs on its own job (`eventQueueJob`) so
  the caps job can finish; a region with no `EventQueueGet`
  starts no queue. The queue's `onSimEvent` follows only
  TeleportFinish (anything else is ignored), queues the re-enter
  (`QueuedReenter`: the destination + whether it is a teleport +
  the circuit code to enter with — the event's, the base's rule;
  a crossing keeps the current circuit's code), and the shared
  `reenterLoop` follows it the same way it follows a CrossedRegion
  (same session / agent, `clearWorld` before the new circuit,
  the arrival position as the camera's start). A teleport arrival
  reports through the new `onTeleportArrived` listener and never
  counts as a crossing (`crossingCount` / `pendingCrossing` are
  the circuit's CrossedRegion only, and `onRegionChanged` never
  fires for it); a failed arrival reports through
  `onRegionChanged.Failed` with a "Teleport arrival failed: …"
  reason — the connection is dead, the same as a failed crossing.
  `eventQueueRunning` tells the activity whether a queue is
  polling right now; `eventQueueError` records a dead queue (the
  trunk's rule: five consecutive failures, or a 404). A
  disconnect or a re-enter teardown cancels the queue job, and
  the next region starts its own — the queue restarts on the new
  region's caps, like the base's.
- The activity wiring (`QuestVrActivity.kt`): the
  `onTeleportArrived` listener sets the teleport view's status to
  `ARRIVED IN <region>` and the flat line to
  `teleportArrivedStatusText` ("Logged in as … — arrived in …
  (region …)"); a failed re-enter while the teleport view is open
  sets its status to `TELEPORT FAILED` (the flat line carries the
  reason). `sendTeleport` / `sendTeleportHome` read
  `eventQueueRunning` at send time: a cross-region request says
  `TELEPORTING TO <name>...` / `TELEPORTING HOME...` while the
  queue runs, and keeps the `LOG IN AGAIN AFTER THE MOVE` warning
  while it does not — the status is the send-time read, and the
  arrival listener overwrites it when the re-enter lands. The
  teleport view's cross-region hint is now state-driven
  (`TeleportPanelState.arrivalHandled`): drawn only while the
  queue is not running.
- `ProbeHarness.kt`: section 74 (17 checks).

## What the wearer sees

- TELEPORT to another region, with the queue running: the status
  says `TELEPORTING TO <name>...`, then `ARRIVED IN <name>` when
  the re-enter lands — no fresh login, no hint on the view
  beforehand.
- TELEPORT to another region, with no queue (a region that
  offers no `EventQueueGet`, or a dead queue): the view still
  warns before the tap, and the status still says `TELEPORTING
  TO <name> - LOG IN AGAIN AFTER THE MOVE` — the wearer logs in
  again after the move, as before.
- HOME works the same way: `TELEPORTING HOME...` with the queue,
  the warning without it.
- A failed arrival says `TELEPORT FAILED` on the view and the
  reason on the flat line ("…log in again to reconnect").
- The flat status line carries the same last result (`— Teleport:
  ARRIVED IN <name>`) so the wearer can read it without
  reopening the view.

## Honesty rules (all harness-checked)

- A TeleportFinish with no usable Info block is dropped — the
  session stays where it is, never re-entered on a guessed
  destination (the base's rule, and its RegionSwitchTest's).
- A teleport arrival never counts as a crossing and never
  reports as one: `crossingCount` stays, `pendingCrossing`
  stays null, `onRegionChanged` never fires for it.
- The re-enter enters with the event's circuit code (the base's
  rule), never the current one when the event names another.
- The arrival position is the event's Location only when it is
  a 3-number array; anything else reads as the region default,
  and the new region's AgentMovementComplete is the authority —
  the camera may sit on the event's word for a tick, never on a
  guess.
- The send-time status never promises an arrival the queue
  cannot bring: with no queue running, the view + status say the
  wearer logs in again after the move.
- A dead event queue records its error and stops polling (the
  trunk's rule); cross-region arrivals stop with it, and the
  next teleport's send-time read says so instead of promising.

## Still owed

- The OpenSim stale-presence retry the base keeps (one automatic
  re-send of the teleport request when a TeleportFinish arrival
  cannot be entered — `lastTeleportRequest` / `teleportRetriesLeft`
  in the base): this shell reports the failure and asks for a
  fresh login instead. That is the next teleport follow-up if Joe
  wants the retry.
- A `<vector3>` element anywhere in an event-queue poll body
  would make the vendored trunk LLSD parser throw (it knows
  binary / map / array, not vector3) — the queue would count
  failures and die after five. The wiki documents vectors as
  arrays of reals, and the base carries the same parser, so this
  is a known risk, not a seen failure; teaching the vendored
  parser `<vector3>` is a follow-up if a grid ever sends one.
- Landmark teleport (`teleportLandmark` — the trunk builder exists,
  the view has no landmark picker yet).
- First run on a Quest.

## Verify

Host-verified by ProbeHarness section 74 (17 checks, harness 1253
total): the TeleportFinish parse (Info as a list / as a bare map,
SimIP binary + string, the circuit-code / seed / position / look
defaults, the refusals — missing or empty Info, missing SimPort,
a SimIP of the wrong size or type, a short Location reading as
absent), the crossing conversion, the arrived status text, the
panel hint (hidden while the arrival is handled, shown while it
is not), the queue start after the caps land, the TeleportFinish
re-enter (the destination host / port, the event's circuit code
on the new circuit, the arrival position on the first AgentUpdate,
no crossing counted or reported, the queue restarted on the new
region's caps), the unusable-Info drop, the disconnect stopping
the queue, and no queue without EventQueueGet. Plus the android
compile clean + NDK compile clean (real + stub) + the host probe /
session / swapchain / copy / frame / sample / filament / quad /
face checks the verify runs. Everything is UNVERIFIED-ON-DEVICE
until a real Quest runs it.
