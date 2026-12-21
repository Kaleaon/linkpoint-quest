# M6 step 586 — simulator IPs refuse non-canonical forms

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `e9072a000f048ba20ba9e0f5f4abe772e2a43b73`
(local `2cf65545893b3aa4a6d23b5e5f58488428a27c0f`,
tree `37c94fa3e24afc3e8854588c6b9e162d850b586c`
verified local = remote).

## The gap

The grid names a simulator by dotted
IPv4: the login reply's `sim_ip` and
TeleportFinish's `SimIP` (four bytes in
binary form, a dotted string in string
form). Step 564 made the TeleportFinish
port exact and step 585 the login ids,
but the address string stood unchecked
at both shell gates —
`parseTeleportFinish` took any string,
`RegionFacts.fromLogin` took the login
`sim_ip` and `sim_port` as handed.

The dial resolves whatever string it is
given: `InetAddress.getByName` accepts
hostnames, `127.1`, octal `0177.0.0.1`,
and a bare integer like `2130706433`,
all naming hosts the grid never named
in dotted form; `999.0.0.1` and a port
of 0 or 65536 named no simulator at
all yet rode into the connect.

## The fix

Shared `parseDottedIpv4OrNull` in
`VrEventQueue.kt`: four decimal octets
0..255, no leading zeros, no sign, no
spaces, ASCII digits only — canonical
form bit-for-bit, anything else null.
The TeleportFinish string form routes
null to its existing refusal (the
session stays where it is, as for a
wrong-size binary); the binary form is
untouched. `RegionFacts.fromLogin`
routes a non-canonical `sim_ip` or a
port outside 1..65535 to its existing
null ("no region").

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Trunk-core login parse: vendored, a
  SEAM divergence if taken; the shell
  gate is `RegionFacts.fromLogin`.
- CrossedRegion ip: trunk binary
  decode, already four bytes.
- Seed capability URLs: the capability
  route, not a dial address.

## Verification

Harness section 640, 8 checks, 7418
total; `verify.sh` list updated (the
harness file joins the compile line).
Whole `verify.sh`: harness PASS,
Android compile passed, native 127
(NDK gone).
