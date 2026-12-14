# M6 step 344 — a simulator kick disconnects with the reason

Landed Dec 14, 2026. Remote: 5ab6965d.

## Why this step

The label-fit and empty-hint surveys are exhausted
(step 343), so this run surveyed the inbound side:
which decoded `Incoming` types does
`RegionConnect.onMessage` never dispatch? Most of the
undispatched set is honestly dead — TerrainLayer,
AvatarAppearance and GenericStreaming are consumed by
the session store's object path; UuidNames /
UuidGroupNames are never requested (display names ride
the GetDisplayNames capability); DirClassifiedReply,
ParcelAccessListReply, the avatar notes/picks/
classified replies and EstateCovenantReply answer
requests this shell never sends; the full
ObjectProperties answers a request the shell does not
make (inspect rides ObjectPropertiesFamily);
SimulatorViewerTime is not read because the
environment fetch owns the sun; LogoutReply answers a
logout this shell never sends (disconnect just closes
the circuit).

One was a real gap: **KickUser**. The vendored
`Messages.parse` decodes it (Low 163, the simulator's
reason string), but `onMessage` had no arm for it, so
a kick — duplicate login, region restart, estate ban
— fell through and was ignored. The session stayed
CONNECTED, idle AgentUpdates kept riding a dead
circuit, parcel music kept its connected gate open,
and a minute later the watchdog disconnected with a
generic "The simulator stopped responding" and the
grid's actual reason lost. The trunk's
`ViewerSession` disconnects at once with the reason
(`ViewerNotice.Disconnected(reason.ifBlank { "You
were disconnected by the simulator" })` + teardown);
this shell now does the same.

## What landed

- `RegionConnect.onMessage` gains a KickUser arm:
  only a CONNECTING or CONNECTED session can be
  kicked (a stale kick after a disconnect changes
  nothing); `lastError` carries the reason, a
  mid-handshake connect completes as Failed with the
  reason instead of riding out the 30 s handshake
  timeout, `disconnect()` lands (circuit closed,
  loops stopped, re-enter cancelled), and the new
  `onKicked` listener fires after the disconnect so
  it reads DISCONNECTED.
- `kickReason` (the trunk's blank default, non-blank
  verbatim) and `kickStatusText` ("Logged in as …
  — <reason> (log in again to reconnect).", the
  failed-crossing line's shape) beside
  `regionChangeStatusText`.
- The activity wires `onKicked` like a region change:
  follow ends, world sounds and parcel music stop,
  the flat status line and VR panel name the reason,
  and an open teleport/landmark view reads
  TELEPORT FAILED instead of standing on a move that
  can never land.
- No new wire, no trunk change, so no SEAM entry is
  owed.

## Verification

ProbeHarness section 398 (10 checks, harness 4717
total) in tools/ProbeHarnessKickUser.kt, compiled
beside ProbeHarness.kt by verify.sh, like sections
332–397, with its own fake circuit. Verify run 1
had one unrelated failure (the texture-fetcher
caps-wait check timing out under concurrent load;
all 10 new checks passed); run 2 exit 0
"M2 verify OK". The checks: the blank-reason
default, the status line both ways, a connected kick
disconnecting at once, the reason in `lastError` and
the listener exactly once, the circuit closing, a
blank reason disconnecting with the trunk default, a
mid-handshake kick failing the connect promptly with
the reason, a second kick changing nothing, a clean
reconnect after a kick, and a live session standing
when no kick arrives.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — the undispatched-
inbound survey is done (the rest answer requests
this shell never sends, or are consumed by the store).
