# M6 step 588 — caps reply URLs refuse non-canonical forms

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `062ae1df9d0938ccdb6395a57406618377a77611`
(local `03257e886377572daa6fe2df3d711ecc1fe71e43`,
tree `faca8a96ab00b5077b348ead2520495f2215df1c`
verified local = remote).

## The gap

Step 587 made the seed capability URL
canonical and left the caps reply's
per-capability URLs. The seed POST
answers with a map of bearer URLs the
shell then GETs/POSTs as-is:
`EventQueueGet` (the long-poll),
`ExtEnvironment`, `GetMesh2`/`GetMesh`,
`GetTexture`, `ViewerAsset`,
`FetchInventoryDescendents2`,
`GetDisplayNames`, `GroupMemberData`,
`ObjectMedia`/`ObjectMediaNavigate`,
`AcceptGroupInvite`/`DeclineGroupInvite`,
`ChatSessionRequest`. No shell gate
checked any of them, so the aliasing
the seed refused — userinfo dialling a
host other than the one named first,
short/octal/bare-integer hosts resolving
through `InetAddress` aliases, ports
past 65535, fragments — would point a
bearer request at an endpoint the grid
never named in canonical form.

## The fix

Shared `canonicalCapabilities` in
`VrEventQueue.kt` filters the map once,
where it lands, keeping only values
`parseSeedCapabilityOrNull` (step 587)
accepts: lowercase `http://`/`https://`,
lowercase hostname / canonical dotted
IPv4 / bracketed IPv6, optional port
1..65535 with no leading zeros, `/` path
(query allowed) with valid `%HH`
escapes, no userinfo, fragment,
backslash, space or control. Canonical
entries pass bit-for-bit, order kept; a
refused URL is dropped, reading absent
to every consumer — the form each
already handles (no event queue, no
fetch, a send returning false). The
connect and the canonical entries stand.

Both landing sites filter:
`RegionConnect.fetchCapsAndEnvironment`
(the stored `capabilities` map, the
event queue and the environment fetch
all read the filtered map) and
`EnvironmentFetch`'s seed variant.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Trunk `Caps.fetch` reply parse:
  vendored, a SEAM divergence if taken;
  the shell filter above is the check.
- Media/parcel URLs: user-facing
  content, not a bearer capability.

## Verification

Harness section 642, 8 checks, 7434
total; `verify.sh` list updated (the
harness file joins the compile line).
Whole `verify.sh`: harness PASS,
Android compile passed, native 127
(NDK gone). First run failed only the
texture-fetcher caps timing flake;
rerun passed.
