# M6 step 923 — network state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 921 named three unclaimed system contracts; 922 took
becoming-noisy, this takes connectivity. Nothing in the
shell read `ConnectivityManager`, and the manifest
(step 903, docs/M6-MANIFEST-NETWORK.md) deliberately left
`ACCESS_NETWORK_STATE` undeclared until a consumer
existed. The cost: a Quest with Wi-Fi off, or joined to a
captive-portal network with no validated internet, gave
the wearer no word of it. Login hung until the HTTP
timeout named some socket error. A network drop
mid-session froze the world silently until the simulator
timed the circuit out — indistinguishable from a region
hang, a viewer hang, or a dead grid.

## Decision

Four states, kept distinct like the capture capabilities
(pure, in `quest/network/NetworkState.kt`):

- `UNKNOWN` — no read has landed, or the platform refused
  the callback. Never read as offline, never gates,
  never alarms.
- `OFFLINE` — no default network at all.
- `UNVALIDATED` — a default network stands but Android
  has not validated internet on it: captive portal,
  still probing, or a LAN-only network.
- `ONLINE` — validated internet
  (`NET_CAPABILITY_VALIDATED`).

`networkAvailability(hasDefaultNetwork, validated)` folds
one platform read: no default network is OFFLINE whatever
a stale validation word says; a standing network is
ONLINE only once validated.

Only OFFLINE gates anything, and only the login attempt
(`networkLoginAllowed`): with no network at all the
attempt cannot reach any grid, LAN included, so it
refuses at once — "No network — check the headset's
Wi-Fi, then log in." — instead of hanging to the HTTP
timeout. The password and MFA code clear on the refusal
exactly as after an attempt; they never linger for a
retry the wearer did not ask to arm.

UNVALIDATED never gates. A LAN OpenSim grid is reachable
on a network Android never validates, and validation lags
a fresh join; gating it would lock out exactly the local
grids the cleartext decision (step 903) exists for. The
attempt's own error speaks if the grid is unreachable.

A drop mid-session never tears the circuit down here. A
transient roam can resume on the same address, and the
simulator's own timeout is the arbiter of a dead circuit;
the viewer inventing a disconnect on a two-second roam
would be worse than the freeze. The state surfaces
instead: the flat status always names it
(`Network: online / offline / connected, internet
unvalidated / unknown`), and the in-world loop line
carries `— NO NETWORK` / `— NETWORK UNVALIDATED` only
while a state explains a frozen world (ONLINE and UNKNOWN
say nothing). Both clear themselves when the network
returns; no auto-relogin is attempted — if the circuit
died under the drop, the existing disconnect path owns
that word.

Platform half, in the activity: the state is read once
at create (`activeNetwork` + capabilities) and followed
by `registerDefaultNetworkCallback` on the main looper,
so every write is UI-thread. `onAvailable` and
`onCapabilitiesChanged` refine UNVALIDATED to ONLINE when
validation lands; `onLost` re-reads instead of assuming
offline (another network may already be the default);
`onUnavailable` is OFFLINE. A refused registration leaves
UNKNOWN standing and the viewer behaves exactly as before
this step. The callback unregisters in `onDestroy`.

Manifest: `ACCESS_NETWORK_STATE` declared beside
`INTERNET` — normal install-time permission, no runtime
prompt, reads state only. The step-903 harness pin that
asserted its absence now asserts exactly one declaration.

Incidental fix in the same chain: the loop line's
stop-reason suffix was a discarded expression (a missing
`+` before `(loop.stopReason…)`), so a stopped loop never
said why. It is chained now and will actually show.

Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 977, 11 checks (10284 total): the
four-state fold, the login gate (offline only), status
words, loop-line silence for online/unknown, the single
permission declaration, callback-on-main-looper + create
read, refused-registration UNKNOWN, lost-re-reads, the
gate inside `onLoginClicked` before its thread with
secrets cleared, and both status lines carrying the
state.

## First Quest run

Wi-Fi off at the login form: flat status reads
`Network: offline`, LOG IN refuses at once with the
no-network message and clears the password. Join a
captive-portal network: `connected, internet
unvalidated`, login still attempts. LAN OpenSim on an
unvalidated network: login succeeds. In-world, drop
Wi-Fi: loop line gains `— NO NETWORK`, world freezes,
circuit not torn down; restore Wi-Fi inside the
simulator's timeout: line clears, world resumes. Confirm
Horizon OS delivers the default-network callback to a VR
activity and that validation state matches its own
Wi-Fi UI.

## Landing

Whole verify.sh, one run: section 977 all 11 PASS,
no FAIL, harness + Android compile passed (reached
native), native 127 expected (NDK gone). Harness
total 10284 checks.

Landed Dec 28, 2026 as remote
47cc1ccb7529554f1f405b92931a485a1fd30ad3
(tree 2eb2681f5f50a89563f8e5744444edd515455f4e,
verified local=remote). UNVERIFIED-ON-DEVICE.
