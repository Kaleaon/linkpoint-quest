# M6 step 490 — login secrets never ride a toString

UNVERIFIED-ON-DEVICE.

## Survey

Steps 487-489 closed address leaks in
logs, status words and exception text.
Surveying the login path for the same
class: the shell login types in
`quest/login/CoreLogin.kt` are data
classes, so their generated `toString`
printed every field verbatim —
`QuestLoginRequest` the password and
MFA token, `LoginRegionFacts` the seed
capability (a bearer address), the
session id and the circuit code, and
`CoreLoginResult.LoggedIn` the region
facts nested inside it. The file's own
rules say the password is never logged
or embedded in a result string and the
session tokens never stand in a status
string, yet any log line, status word
or bug report that interpolated one of
these objects would have carried the
secrets whole.

## What landed

- `quest/login/CoreLogin.kt` (shell
  file, no vendored divergence, no
  SEAM change): each of the three
  types overrides `toString` with its
  secrets standing `<redacted>` —
  password and MFA token on the
  request; circuit code, seed
  capability and session id on the
  region facts; the logged-in result
  nests the redacted region word and
  counts its skeleton and buddies
  instead of listing them. Non-secret
  fields (grid, name, host, port,
  agent id) stay for diagnosis, and
  every field itself is untouched, so
  login and region connect read the
  same values as before.

## Verification

Harness section 544, 13 checks: the
request word hides password and MFA
token and stands both redacted while
keeping grid and name; the region
word hides seed capability, session
id and circuit code while keeping
host and port; the logged-in word
hides both nested secrets while
keeping name and agent; the secrets
still reach their fields; all three
overrides stand in source. No check
claims a login ran.

## Landing

Step landed Dec 18, 2026: remote
63d6f5589fac107e3005af87b2c96554755b50fc,
tree a30c04654622555d423d4396b109055f800202fd
verified local = remote, sync
gate OK, standing 422 on
ref-create, patch_ref 200, head
re-read separately. Verify: one
run passed the harness (6505 total,
section 544's 13 checks included)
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
