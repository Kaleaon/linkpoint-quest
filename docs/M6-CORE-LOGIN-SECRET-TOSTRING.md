# M6 step 491 — core login secrets never ride a toString

UNVERIFIED-ON-DEVICE.

## Survey

Step 490 redacted the shell login
types. Surveying the vendored trunk
types they bind to, in
`core/login/Login.kt`: `LoginRequest`
and `LoginResult` are data classes, so
their generated `toString` printed
every field verbatim — the request the
password, MFA token and hash, and the
device id (kept raw on this install,
never sent raw); the result the
session and secure session ids, the
circuit code, the seed capability (a
bearer address), the MFA hash, and
the whole raw response map, secrets
included. Any log line, status word
or bug report that interpolated one
of these objects would have carried
the secrets whole.

## What landed

- `core/login/Login.kt` (vendored
  file; divergence recorded in
  docs/SEAM.md, blob pin moved):
  each type overrides `toString` with
  its secrets standing `<redacted>` —
  password, MFA token and hash, and
  device id on the request; session
  and secure session ids, circuit
  code, seed capability, MFA hash and
  the raw map on the result, which
  counts its buddies, skeleton and
  gestures instead of listing them.
  Non-secret fields (grid key, name,
  host, port, agent id) stay for
  diagnosis, and every field itself
  is untouched, so login and region
  connect read the same values as
  before.

## Verification

Harness section 545, 13 checks: the
request word hides password, MFA
token and hash, and device id, stands
them redacted, and keeps grid and
name; the result word hides seed
capability, both session ids, circuit
code, MFA hash and the raw map while
keeping name, host and port and
counting its lists; the secrets still
reach their fields; both overrides
stand in source. No check claims a
login ran.

## Landing

Step landed Dec 18, 2026: remote
e9d0181bda91d33a7c851dded5bb386ff188faaa,
tree 4969880a1b42b16f14bb770e09484fdfeac35280
verified local = remote, sync
gate OK, standing 422 on
ref-create, patch_ref 200, head
re-read separately. Verify: one
run passed the harness (6518 total,
section 545's 13 checks included)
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
