# M6 step 856 — a connect callback belongs to its login

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire: nothing extra is sent — a
stale callback simply drops instead of landing.

## Survey

Step 855's candidate verified in part. Of the remaining
`runOnUiThread` sites in the activity, most are
`renderStatus()` re-reads of current state (a stale post
re-renders the new state, harmless), and the rest already
judge identity: the inspect notices name their object, the
profile / pick / classified landings name their peer or
fetch, balance refresh judges its request, the export and
login-connect landings judge their generation (steps
850/855), and the Enter-VR thread is single-flight behind
its disabled button.

The unjudged set was the region connect's status
callbacks — `onRegionChanged`, `onKicked`,
`onTeleportArrived`, `onTeleportRetry`. They are lambdas
captured at connect construction, naming the login only
through the captured result's avatar name, and they write
the login status line (plus the teleport status on a
failed re-enter / kick) after first cancelling the follow,
stopping the world sounds and parcel music, and — on a
teleport arrival — recording teleport history and saving
it under the activity's current agent.

That is reachable across a re-login: a fresh login
replaces `regionConnect` wholesale but only launches the
old one's `logout()`, which sends LogoutRequest and waits
up to 5 s for the LogoutReply with the old circuit still
collecting (disconnect happens after the wait). Inside
that window the old login's kick, region crossing /
failed re-enter, or teleport arrival still dispatches —
overwriting the new login's status line with the old
avatar's name, cancelling the new login's follow,
stopping its sounds, standing TELEPORT FAILED on its
teleport view, and saving the old arrival into the new
agent's teleport history.

## Fix

- `connectCallbackLandingStands` (xr/VrLoginPrefill.kt,
  beside step 850's `loginConnectResultStands`): the
  captured login generation is still current AND the
  activity's session is still the captured agent. The
  generation is the connect's identity here — the
  callbacks are constructor lambdas and cannot name the
  connect itself — and it is already `@Volatile`, bumped
  on the UI thread where a fresh login replaces the
  session.
- Each of the four callbacks judges at entry, before any
  side effect (follow cancel, sound stop, history
  record, teleport status), and drops whole via a named
  lambda label when stale.
- The three callbacks that post a status rewrite judge
  again inside the UI-thread landing, before the
  `loginStatusView` write — the same thread where a
  fresh login bumps the generation, so a login landing
  between callback entry and the UI post cannot be
  overwritten either. The retry callback's only write
  is its entry-judged teleport status; its post is a
  bare `renderStatus()` re-read.

## Verify

Harness section 910 (`tools/ProbeHarnessCallbackLanding.kt`),
10 checks: the predicate's four corners, all four
callbacks judge at entry with generation + agent inputs,
the entry judge precedes each side effect, stale entries
drop via their labels, the three status landings
re-judge and drop via `return@runOnUiThread`, the
re-judge precedes the status write, and the predicate is
defined and imported. Whole `verify.sh` results and
remote shas in the session note. UNVERIFIED-ON-DEVICE.

## Next

First Quest run: re-login, then have the old session
kicked / crossed before its logout reply lands — the new
login's status, follow and history stay its own.
Candidate: the connect's remaining callbacks in the same
logout window (chat / IM / group / presence feeds judge
nothing either), and the covenant / parcel-access status
clears, which judge only their surface being open.
Layer 2 still base-blocked.

## Landing

Step landed Dec 26, 2026: remote
6add0424be8b0e0255d483ac30bf4e1af617a5d5, tree
8b8dc8edb70f60beb98132a4b8fc5dd7ff0c6de4 verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: whole `verify.sh` run — harness section 910
all 10 PASS (9615 total), Android compile stage
passed (reached native), native 127 expected
(NDK gone). UNVERIFIED-ON-DEVICE.
