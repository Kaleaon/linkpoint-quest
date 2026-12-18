# M6 step 492 — crossing secrets never ride a toString

UNVERIFIED-ON-DEVICE.

## Survey

Steps 490–491 redacted the shell and
core login types. Surveying the types
that carry a region crossing, three
data classes still printed their
secrets verbatim: the vendored
`Incoming.CrossedRegion`
(`core/net/Messages.kt`) its seed
capability, the shell's
`CrossedRegionFacts`
(`quest/session/RegionConnect.kt`) its
seed capability, and
`TeleportFinishFacts`
(`quest/xr/VrEventQueue.kt`) its seed
capability and circuit code. A seed
capability is a bearer <redacted>, so any
log line, status word or bug report
that interpolated one of these objects
would have carried it whole — the same
leak class the login steps closed, on
the crossing path every region change
and cross-region teleport rides.

## What landed

- Each of the three types overrides
  `toString` with its secrets standing
  `<redacted>` — seed capability on
  all three, circuit code on the
  TeleportFinish facts. Host, port,
  region handle and the position /
  lookAt vectors (rendered as values,
  not array identities) stay for
  diagnosis, and every field itself is
  untouched, so the re-enter loop reads
  the same values as before.
- `Messages.kt` is a vendored file;
  the divergence is recorded in
  docs/SEAM.md and the blob pin moved
  (the SEAM pin line had also lagged
  the harness pin; both now stand at
  the current blob). The other two
  files are shell-owned, no SEAM entry
  owed for them.

## Verification

Harness section 546, 13 checks: each
word hides its seed capability and
stands it redacted while keeping host,
port and handle; the TeleportFinish
word also hides and redacts the
circuit code; the secrets still reach
their fields; the converted crossing
facts carry the seed while their word
hides it; all three overrides stand
in source; the position renders as
values. No check claims a crossing ran.

## Landing

Step landed Dec 18, 2026: remote
ef84dc7e8d5e92e1fe3b7ff26248f31f9e848038,
tree cc99d48115776ddb4c3e9fd2263b3f8625ffea09
verified local = remote, sync
gate OK, standing 422 on
ref-create, patch_ref 200, head
re-read separately. Verify: one
run passed the harness (6531 total,
section 546's 13 checks included)
and the Android compile stage,
then the native stage stopped
exit 127 — the NDK r27c tree is
gone from this VM (disk cleanup;
no download taken, source-only).
This step touches no native code,
so the stages covering it passed;
the native check is owed once an
NDK stands again.
UNVERIFIED-ON-DEVICE.
