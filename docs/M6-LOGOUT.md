# M6 step 345 — a graceful logout

Landed Dec 14, 2026. Remote:
caab123aef08957a25d59fcbbbbc0a047ab93012.

## Why this step

The inbound-dispatch survey (step 344) and the
label-fit survey (step 343) are exhausted, so this
run surveyed the outbound side: which of the 141
vendored `Messages` builders does this shell never
call? 44 are never called. Most are honestly dead
here *and* in the trunk — parcel editing
(`parcelBuy`, `parcelDeedToGroup`, `modifyLand`,
`parcelPropertiesUpdate`, the access-list pair),
object editing (`objectAdd`, `objectShape`,
`objectImage`, `objectExtraParams`, `objectDelink`,
`objectDuplicate`, `multipleObjectUpdate`, …),
classifieds and picks, estate covenant/owner
messages, `uuidNameRequest`/`uuidGroupNameRequest`
(display names ride the capability),
`agentDataUpdateRequest`, `agentSetAppearance`,
`agentCachedTexture`, `soundTrigger`, `abortXfer`,
`setAlwaysRun` (run already rides the FAST control
flags), `agentSit` (sit rides AgentRequestSit +
the staged flags). Folder move/delete
(`moveInventoryFolder`, `removeInventoryFolder`)
are real but larger — the inventory panel's arms
are item-shaped today; they stay a named later
chunk.

One was small and real: **`logoutRequest`**
(Low 252). The trunk's `ViewerSession.logout()`
sends it and awaits the LogoutReply (5 s) before
teardown, on every logout. This shell never sent
it — step 344's survey even recorded LogoutReply
as "answers a logout this shell never sends".
`disconnect()` just closed the circuit, so the
avatar ghosted in-world until the simulator timed
the dead circuit out (a minute of silence, the
watchdog's own budget), and a re-login's old
session lingered beside the new one the same way.
Sending it fire-and-forget would not have fixed
that: `Circuit.send` queues onto a channel and
`close()` cancels the send loop, so the packet
could die unsent — the reply wait is what makes
the send real, which is why the trunk waits.

## What landed

- `RegionConnect.logout(timeoutMs =
  LOGOUT_REPLY_TIMEOUT_MS)`: the trunk's shape.
  Only a CONNECTED session sends (anything else
  just disconnects); LogoutRequest goes out, the
  LogoutReply is awaited up to the trunk's 5 s,
  then `disconnect()` lands either way. A second
  call while one stands awaits the same reply
  instead of sending twice.
- `RegionConnect.onMessage` gains the LogoutReply
  arm: it completes the logout in flight; a stale
  or duplicate reply changes nothing.
- `disconnect()` itself sends nothing, so the
  kick path (step 344), the silence watchdog and
  the region re-enter (which closes the circuit
  directly, never through `disconnect`) stay
  logout-free — a crossing or teleport arrival
  must never log the agent out of the grid.
- The activity logs out at its two teardown sites:
  `onDestroy` awaits it (bounded by the 5 s cap;
  the reply normally lands in milliseconds, and
  the collection scope is the IO region scope, so
  the wait cannot starve it) before cancelling
  the scope, and a fresh login launches the old
  connect's logout on the region scope instead of
  disconnecting it outright, so the old session
  ends on the grid without blocking the new one.

No new wire and no trunk change — the builder and
the reply decode were already vendored — so no
SEAM entry is owed. Harness section 399, 10 checks
(4727 total): the 5 s budget; connected logout
sends once and disconnects on the reply; the
request carries this agent + session and is
reliable; no reply disconnects at the budget; a
plain disconnect, a post-disconnect logout and a
kick each send none; a stale reply changes
nothing; two concurrent logouts send one request;
reconnect after logout connects and logs out
clean.

UNVERIFIED-ON-DEVICE until a real Quest runs it —
in particular the `onDestroy` wait and the
re-login overlap (the old session's loops run
until its logout lands, up to the 5 s cap, beside
the new connect) want a device verdict.
