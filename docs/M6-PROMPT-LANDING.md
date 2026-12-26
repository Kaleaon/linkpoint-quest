# M6 step 861 — a prompt callback belongs to its login

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire: nothing extra is sent — a
stale callback simply drops instead of landing, and the
name ask it would have made on the new connect never
happens.

## Survey

Step 860's candidate verified whole: none of the eight
callbacks judged which login they belonged to.

- `onScriptDialog` / `onScriptQuestion` judged nothing.
  They enqueued into queues a fresh login empties,
  mute-checked against the *new* login's mutes, and opened
  the panel there — an old login's script prompt (or
  permission request, answerable with GRANT) standing in
  the new login.
- `onProfile` / `onAvatarNotes` / `onAvatarPicks` /
  `onAvatarClassifieds` judged nothing. They joined caches
  a fresh login empties — the old login's private notes
  about a resident included — and cleared a same-peer ask's
  clock and status line; the profile reply also asked for
  the partner's name through `regionConnect` — after a
  re-login, the *new* connect.
- `onPickInfo` matched only a pick id, so it could consume
  a same-pick ask the new login had just started, clearing
  its clock and status.
- `onPayPrice` judged nothing and joined the inspect cache
  a fresh login empties.

That is reachable across a re-login: a fresh login empties
the dialog and question queues and the profile / notes /
lists / inspect caches, but only launches the old
connect's `logout()`, which sends LogoutRequest and waits
up to 5 s for the LogoutReply with the old circuit still
collecting (disconnect happens after the wait). Inside
that window the old login's prompts and replies still
dispatched into the new login's state.

Surveyed beside them and left for the next step, not
claimed safe: `onWearables` and `onAvatarAnimation` judge
only the agent id, which a same-account re-login passes.

## Fix

- The same `connectCallbackLandingStands` judge as steps
  856–860 (captured login generation still current AND the
  session still the captured agent; the predicate's KDoc
  now names the prompt callbacks too).
- Each of the eight callbacks judges at entry, before any
  side effect (mute check, enqueue, panel open, cache
  join, pick match, clock/status clear, name ask, UI
  post), and drops whole via a named lambda label when
  stale.
- No UI-thread re-judge: the entry judge already keeps a
  stale callback from posting at all — the writes
  themselves are entry-judged, like steps 857–860.

## Verify

Harness section 915 (`tools/ProbeHarnessPromptLanding.kt`),
10 checks: all eight callbacks present and judged at entry
with generation + agent inputs, the entry judge precedes
each primary effect, the mute checks and panel opens, the
partner name ask, the clock and status clears, the pick
match and UI posts; stale entries drop via their labels;
the wearables/animation callbacks stand agent-judged with
no entry judge (the next candidate); exactly one entry
judge per callback; the predicate is defined, imported,
and its KDoc names this step. Whole `verify.sh` results
and remote shas in the session note.
UNVERIFIED-ON-DEVICE.

## Next

First Quest run: re-login (ideally as a different account,
then again as the same account), then have the old session
receive a script dialog / permission request and profile /
notes / picks / classifieds / pick-info / pay-price
replies before its logout reply lands — the new login's
queues, caches, clocks and panel stay its own, and no name
ask sends on its connect.
Candidate: the connect's remaining callbacks in the same
logout window (wearables / avatar animation / sit
response, object properties family + full, group profile /
roles / titles / notices) — survey-verify which judge only
an id or nothing; wearables/animation already known to
judge only the agent id.
Layer 2 still base-blocked.

## Landing

Step landed Dec 26, 2026: remote
56da619c35e5e33399af4fdfdadd4f69e5bf2a48, tree
b7453a7c67cbcfab72c731197656d4527e155528 verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: whole `verify.sh` run — harness section 915
all 10 PASS (9665 total), Android compile passed,
native 127 expected (NDK gone).
UNVERIFIED-ON-DEVICE.
