# M6 step 850 — the connect result belongs to its login

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire: nothing extra is sent — a
stale landing simply drops instead of writing the form.

## Survey

Step 849's candidate: other silent per-login launches in
the connect coroutine with the same cross-login landing
shape. Surveyed in code:

- The caps/environment job (`fetchCapsAndEnvironment`,
  RegionConnect) and the own-name `resolveDisplayNames`
  launch it spawns are state-guarded (`CONNECTED` checks,
  caps job cancelled with the circuit) and belong to their
  own `RegionConnect` instance; a re-login builds a fresh
  instance and logs the old one out, so their landings die
  with the old instance rather than merging into the new
  login's state. (A same-instance re-enter crossing is a
  different shape — see Next.)
- The connect coroutine's own landing in
  `QuestVrActivity` was not guarded at all. The launch
  awaits `rc.connect(facts)` through the handshake, then
  its `Connected` branch wrote `loginStatusView` and its
  `Failed` branch wrote `loginStatusView` plus
  `formStatusError = true`, naming no login. The silent
  root/outfit fetches after a `Connected` landing got
  their generation in step 849; the status landing in the
  same coroutine did not.
- The failure path is not a narrow race: a re-login
  mid-handshake replaces `regionConnect`, bumps
  `loginInventoryGeneration`, and launches `old.logout()`,
  which disconnects the old connect and makes it return
  `Failed` — so the old login's failure landing overwrote
  the new login's "connecting" status and stood the form
  error flag over a healthy login. A slow `Connected`
  landing did the same with the old avatar/region name.

## Fix

- `loginConnectResultStands` (VrLoginPrefill.kt): the
  result stands only while its captured login generation
  (step 849's `loginGeneration`, captured where the fresh
  login replaces state) is still current AND its region
  connect is still the activity's current one
  (`regionConnect === rc`).
- Both branches judge it inside their `runOnUiThread`
  landing. The UI thread is where a fresh login bumps the
  generation and replaces `regionConnect`, so judgement
  and replacement cannot interleave; a stale landing
  writes neither the status line nor the error flag and
  does not refresh the form snapshot.
- The root/outfit fetches after a `Connected` landing are
  unchanged — step 849's guard already drops them for a
  stale login.

## Verify

Harness section 904 (`tools/ProbeHarnessLoginConnectResult.kt`),
10 checks: predicate truth table (same login/current
connect stands; later login, replaced connect, and both
drop; generation zero), both branches judged against the
captured generation and connect identity, the error flag
and connected status inside their guards, and step 849's
fetch guard intact. Whole `verify.sh`: section 904 all
PASS, no FAIL, Android compile passed, native exit 127
expected (NDK gone Dec 20). Total and remote shas in the
session note. UNVERIFIED-ON-DEVICE.

## Next

First Quest run: re-login while the first connect is
still handshaking — the form should keep the new login's
status and no error flag. Candidate: same-instance
re-enter landings inside RegionConnect (caps/environment
and ObjectMedia/head-probe completions judge only
`state == CONNECTED`, so a blocking HTTP fetch from the
old region can land after a crossing re-enters the new
one; media-navigate already carries a circuit epoch as
the precedent) — survey-verify.

## Landing

Step landed Dec 25, 2026: remote
159a725b6ff46f3f1b0823c5a0435aabfa444397, tree
c817c68c172b92fbdab8952fcd2296f0a2167e48 verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: whole `verify.sh` run — section 904 all
10 PASS (9555 total), no FAIL; Android compile
stage passed; native 127 expected (NDK gone).
UNVERIFIED-ON-DEVICE.
