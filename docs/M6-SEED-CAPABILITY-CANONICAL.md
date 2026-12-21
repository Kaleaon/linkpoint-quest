# M6 step 587 — seed capability URLs refuse non-canonical forms

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `020ffead82d473a89e81e023208f0beece307718`
(local `3c928c894de068c5cc61738a3f8d48c31aa3c98b`,
tree `cc5e83e76428a82ba3e92b1d1351d617a1ea62d5`
verified local = remote).

## The gap

The grid hands the seed capability as an
http(s) URL — the login reply's
`seed_capability`, TeleportFinish's
`SeedCapability`, CrossedRegion's seed —
and the shell POSTs the capability list
to whatever string it holds
(`Caps.fetch`). Step 586 made the
simulator address canonical and left the
seed URLs; no shell gate checked the
string, and `parseTeleportFinish` read it
with `toString()`, so a number, map or
list became a "URL" (`12345`,
`{seed=1}`).

The dial resolves whatever it is given
(host check, JDK 21 `URI` /
`InetAddress`): userinfo
`https://sim.example@127.0.0.1/cap`
dials 127.0.0.1, not the host named
first; `127.1` and `2130706433` resolve
to 127.0.0.1 through `InetAddress`
aliases; `0177.0.0.1` is not the dotted
form it resembles; `:0443`, an empty
port, and `:99999` name no endpoint the
grid named. A malformed reply could
point the bearer-seed POST at an endpoint
the grid never named in canonical form.

## The fix

Shared `parseSeedCapabilityOrNull` in
`VrEventQueue.kt`: lowercase `http://` /
`https://`; a lowercase hostname (labels
of `[a-z0-9-]`, no leading/trailing
hyphen or dot), a canonical dotted IPv4
(step 586), or a bracketed IPv6 literal;
an optional port 1..65535 with no leading
zeros; a `/` path (query allowed) of
printable ASCII with valid `%HH` escapes;
no userinfo, fragment, backslash, space
or control. Canonical form passes
bit-for-bit; anything else reads null.

All three shell gates route null to the
existing absent `""` — no caps fetch, as
when no seed is carried, and the UDP
connect / teleport arrival / crossing
stands: `parseTeleportFinish` (string
type only now), `RegionFacts.fromLogin`,
and the CrossedRegion construction in
`RegionConnect`.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Trunk-core login / CrossedRegion parse:
  vendored, a SEAM divergence if taken;
  the shell gates above are the check.
- Caps reply per-capability URLs: the
  next survey in this family.
- Media/parcel URLs: user-facing content,
  not a bearer POST.

## Verification

Harness section 641, 8 checks, 7426
total; `verify.sh` list updated (the
harness file joins the compile line).
Whole `verify.sh`: harness PASS,
Android compile passed, native 127
(NDK gone). First run failed only the
connect-crossing timing flake; rerun
passed.
