# M6 step 862 — a record callback belongs to its login

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire: nothing extra is sent — a
stale callback simply drops instead of landing, and the
name asks it would have made on the new connect never
happen.

## Survey

Step 861's candidate verified, and one wider: the group
member list sits between the notice list and the roles
with the same shape, so eleven callbacks, none judging
which login they belonged to.

- `onWearables` / `onAvatarAnimation` judged only the
  agent/avatar id against the *current* session — a
  different account was stopped, a same-account re-login
  passed, replacing the fresh login's emptied worn set,
  sit echo, and playing-animation set with the old
  session's.
- `onSitResponse` judged nothing: an old approval or
  refusal confirmed/refused a seat in the fresh login's
  emptied sit state and stood its refusal status/error.
- `onObjectPropertiesFamily` / `onObjectProperties`
  judged nothing and joined the inspect cache a fresh
  login empties; the family reply also cleared a
  same-object ask's clock/status and asked for owner and
  group names, the full reply for creator names — through
  `regionConnect`, after a re-login the *new* connect.
- `onGroupProfile` / `onGroupRoles` / `onGroupTitles`
  judged nothing and joined caches a fresh login empties.
- `onGroupNoticesList` / `onGroupNotice` judged only the
  new login's group mute before landing in its emptied
  notices (a pushed notice becoming its latest).
- `onGroupMembers` judged nothing, landed in the emptied
  member cache, and asked for member names through the
  new connect.

That is reachable across a re-login: a fresh login empties
the worn set, sit state, playing set, inspect cache, and
the group profile/notices/members/roles/titles caches,
but only launches the old connect's `logout()`, which
sends LogoutRequest and waits up to 5 s for the
LogoutReply with the old circuit still collecting
(disconnect happens after the wait). Inside that window
the old login's records still dispatched into the new
login's state.

Surveyed beside them and left for the next step, not
claimed safe: `onMoneyBalance` judges nothing (balance,
ledger entry persisted under the current agent, pay
classification), and the teleport start/progress/failed/
local callbacks write status/history naming no login.

## Fix

- The same `connectCallbackLandingStands` judge as steps
  856–861 (captured login generation still current AND the
  session still the captured agent; the predicate's KDoc
  now names the record callbacks too).
- Each of the eleven callbacks judges at entry, before any
  side effect (agent check, mute check, cache join, sit
  outcome, clock/status clear, name ask, UI post), and
  drops whole via a named lambda label when stale. The
  existing agent/mute checks stand behind the judge.
- No UI-thread re-judge: the entry judge already keeps a
  stale callback from posting at all — the writes
  themselves are entry-judged, like steps 857–861.
- The prompt harness segment boundaries and its
  wearables/animation stand-check moved to the new labels
  and now assert the judge is present.

## Verify

Harness section 916 (`tools/ProbeHarnessRecordLanding.kt`),
10 checks: all eleven callbacks present and judged at
entry with generation + agent inputs, the entry judge
precedes each primary effect, the agent/mute checks, the
name asks, the sit outcome/status, the clock/status
clears and UI posts; stale entries drop via their labels;
the money-balance callback stands unjudged (the next
candidate); exactly one entry judge per callback; the
predicate is defined, imported, and its KDoc names this
step. Whole `verify.sh` results and remote shas in the
session note. UNVERIFIED-ON-DEVICE.

## Next

First Quest run: re-login (ideally as a different account,
then again as the same account), then have the old session
receive wearables/animation/sit, object-properties, and
group profile/notices/members/roles/titles/notice replies
before its logout reply lands — the new login's caches,
sit state, clocks and status stay its own, and no name ask
sends on its connect.
Candidate: the connect's remaining callbacks in the same
logout window (money balance + ledger/pay classification,
teleport start/progress/failed/local, mute-list seed, task
inventory, script running, sound, parcel properties/media)
— survey-verify which judge only an id or nothing.
Layer 2 still base-blocked.

## Landing

Step landed Dec 26, 2026: remote
f7170d1b02975cc50d37b356789a99d3cd04606d, tree
d463354e9a7c44f94dc65c55c64cb02681075f32 verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: whole `verify.sh` run — harness section 916
all 10 PASS (9675 total), Android compile passed,
native 127 expected (NDK gone).
UNVERIFIED-ON-DEVICE.
