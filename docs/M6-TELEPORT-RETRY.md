# M6 step 149 — the stale-presence teleport retry

Dec 8, 2026 (remote 5ade27ff63). The step-20 doc's named next teleport
follow-up — "the next teleport follow-up if Joe wants
the retry" — and the answer is yes in the only form
that needs no decision from him: one automatic
re-send, invisible, when a teleport arrival fails
while our presence is still stale on the region we
left. Still UNVERIFIED-ON-DEVICE: first run on a
Quest.

## What it is

A teleport can fail after the grid has already moved
us: the destination never answers the arrival
handshake, the shell reports the arrival failed, and
the region we came from still holds our presence —
the UDP close never told it we left. The base
retries that teleport once, from the old region, and
this shell now does the same. One retry, one second
later, then the failure stands and is reported like
any other.

## The base rule

linkpoint-base `ViewerSession` (head `f251ca87`) keeps
the last request and one retry:

- `lastTeleportRequest` / `teleportRetriesLeft`
  (lines 807–814), all four sends going through
  `sendTeleportRequest` (line 812): a location
  teleport (5157), home (5163), a lure accept (4851),
  and the manual retry (916).
- `retryTeleport()` (lines 905–925): the retry itself,
  one attempt, one second later.
- The arrival enter (lines 1150–1166) waits at most
  `minOf(handshakeTimeoutMs,
  TELEPORT_ARRIVAL_TIMEOUT_MS)` — 12_000 ms
  (line 83) — for the TeleportFinish, so a retry that
  is already running shortens the wait instead of
  starting a fresh full one.
- The stale-failure suppression (lines 1424–1431): a
  TeleportFailed that arrives inside
  `STALE_FAILURE_WINDOW_MS` — 45_000 ms (line 86) —
  after a retry started is the old transfer's failure
  arriving late, and is swallowed, not reported.

## The shell-shaped difference

The base restores the previous circuit on a failed
enter and re-sends on it. This shell cannot: its
`connect()` leaves no circuit behind — a failed
enter closes the destination circuit and the shell
holds nothing to restore. So the retry re-enters the
previous region first (a fresh handshake on the old
sim, which still holds our presence) and re-sends
the stored request there. Same observable behaviour
— one automatic re-send, one second later — but the
retry's fresh TeleportFinish arrives on the old
region's new event queue, and the return leg reports
nothing: no crossing, no arrival, only `RETRYING
TELEPORT...` on the status line. A second failed
arrival reports at once; the retry is spent.

## What landed

- The pure-Kotlin model
  (`quest/xr/VrTeleportRetry.kt`):
  `TeleportRetryRequest` — `Location(regionHandle, x,
  y, z)` / `Home` / `Landmark(itemId)` /
  `Lure(lureSessionId)` — a lure stores only its
  session id, the one thing `TeleportLureRequest`
  carries; a decline sends nothing, so nothing is
  stored. `TeleportRetryState` — `lastRequest`,
  `retriesLeft`, `retriedAtMs` (init
  `-STALE_FAILURE_WINDOW_MS`), `awaitingRetryStart`
  — with `withSent` (stores, one retry),
  `withRetried` (spends one, opens the window),
  `withCleared`, `withRetryStartSeen` (closes the
  window), `isStaleFailure` (awaiting and inside 45
  s), and `arrivalTimeoutMs(handshakeTimeoutMs)`
  (the 12 s cap, only while a retry stands).
  `TELEPORT_ARRIVAL_TIMEOUT_MS` 12_000,
  `TELEPORT_RETRY_DELAY_MS` 1_000,
  `STALE_FAILURE_WINDOW_MS` 45_000,
  `TELEPORT_RETRY_COUNT` 1 — the base's numbers,
  field for field.
- The region connect
  (`session/RegionConnect.kt`): the last request is
  stored on all four sends, only when the send goes
  out — `teleportTo` stores `Location(...)`,
  `teleportHome` stores `Home`, `teleportLandmark`
  stores `Landmark(itemId)`, and a lure accept stores
  `Lure(lure.sessionId)`; a failed arrival with a
  retry left and a previous region to return to
  spends the retry, waits one second, and queues the
  return leg (`QueuedReenter` with `resendTeleport`,
  a flag that reports through `onTeleportRetry` and
  never as a crossing or an arrival); the return leg
  re-enters the previous region, then
  `resendStoredTeleportRequest()` rebuilds the stored
  request through the same trunk builders and sends
  it. `connect()` takes a `timeoutMs` so the retry
  leg waits the shortened arrival timeout. A
  TeleportStart closes the stale window; a
  TeleportFailed inside the window is swallowed and
  closes it; a TeleportLocal clears the stored
  request, so a later failed arrival reports at once.
  `disconnect()` clears the retry — a fresh login
  starts with none.
- The activity (`QuestVrActivity.kt`): `onTeleportRetry`
  sets `RETRYING TELEPORT...` on the status line,
  next to `onTeleportArrived`.

## What is NOT here

- No retry count or delay the wearer can set: one
  retry, one second — the base's rule, not a
  preference. A second failure is reported, never
  retried again.
- No retry of a lure decline or of a teleport that
  never sent: nothing is stored unless the send went
  out, so a refused send retries nothing.
- No re-send on the failed circuit: the shell holds
  no circuit to restore, so the retry pays for a
  fresh handshake on the old region. If the old
  region has since dropped our presence, the return
  leg fails like any other enter and the failure is
  reported.

## Verification

Host-verified by ProbeHarness section 203 (11
checks, harness 2775 total): `withSent` stores the
request with one retry left; `withRetried` spends
the retry and opens the stale window, and a second
spend floors at zero; `withCleared` empties the
state; `isStaleFailure` is true only inside the
window while awaiting (the boundary: +44,999 ms
true, +45,000 ms false); `withRetryStartSeen`
closes the window; `arrivalTimeoutMs` shortens only
while a retry stands (30,000 → 12,000, 5,000 →
5,000, spent → 30,000); a new send overwrites the
stored request and refreshes the retry; a failed
teleport arrival re-sends the stored request once
from the previous region (the destination circuit
takes the login circuit code, the return leg takes
the event's, no crossing and no arrival reported on
the retry return, the re-sent request decoding to
the same handle, coordinates and look); a second
failed arrival reports instead of retrying again
(exactly two sends total, state FAILED); a
TeleportFailed inside the retry window is swallowed
and, after a TeleportStart, reaches the listener;
a TeleportLocal clears the stored request, so a
later failed arrival reports at once. The activity
wiring is covered by the Android compile. No new
wire, no trunk change, so no SEAM entry is owed.

## Still owed

- First run on a Quest.
- The `<vector3>` parser follow-up from the step-20
  doc: only if a grid ever sends one — no grid has,
  so nothing is built for it.

## Next

Unlisted — a failed teleport now retries itself once
before it ever reaches the wearer; the next
genuinely workable M6 piece is the next run's call.
