# M6 step 493 — region secrets never ride a toString

UNVERIFIED-ON-DEVICE.

## Survey

Steps 490–492 redacted the login, core
login and crossing types. The type the
live circuit actually holds was still
exposed: `RegionFacts`
(`quest/session/RegionConnect.kt`), the
data class built from the login reply
and rebuilt on every crossing, whose
own doc says the circuit code and
session id "are never logged, never put
in a status string" — yet its generated
toString printed the circuit code, the
seed capability and the session id
verbatim. Surveying the types around
it, one more of the same class: the
private `QueuedReenter` nests the
crossing facts (seed redacted at step
492) but printed its own circuit code.
The result/state types beside them
(`RegionConnectResult`, `RegionChange`,
`RegionLookup`) nest only `RegionInfo`
or a reason string and carry no token,
so they needed nothing.

## What landed

- `RegionFacts` overrides `toString`
  with the circuit code, seed
  capability and session id standing
  `<redacted>`; host, port and the
  public agent id stay for diagnosis,
  and every field itself is untouched,
  so the connect and re-enter paths
  read the same values as before.
- `QueuedReenter` overrides `toString`
  the same way for its circuit code;
  the nested facts already redact
  their seed.
- The step-492 harness check that
  counted exactly one override in
  RegionConnect.kt now counts the
  three standing there. Both files
  touched are shell-owned, so no
  SEAM entry is owed.

## Verification

Harness section 547, 10 checks: the
region word hides the seed capability,
circuit code and session id and stands
all three redacted while keeping host,
port and agent id; the secrets still
reach their fields; facts built through
`fromLogin` carry the secrets while
their word hides them; the connect
result word carries no secret; both
new overrides stand in source with the
circuit code redacted in each. No check
claims a connect ran.

## Landing

Step landed Dec 18, 2026: remote
e4cd8b16f6258cec1951a755ac27168e57bf1f40,
tree 44339d5a25337fd521c6754a70fc4c66d23a31f5
verified local = remote, sync
gate OK, standing 422 on
ref-create, patch_ref 200, head
re-read separately. Verify: the
first run stopped in the harness
compile — the new section file was
missing from verify.sh's explicit
file list; added to the fixed
script, and the second run passed
the harness (6541 total, section
547's 10 checks included) and the
Android compile stage, then the
native stage stopped exit 127 —
the NDK r27c tree is gone from
this VM (disk cleanup; no download
taken, source-only). This step
touches no native code, so the
stages covering it passed; the
native check is owed once an NDK
stands again.
UNVERIFIED-ON-DEVICE.
