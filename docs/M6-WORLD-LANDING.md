# M6 step 863 — a world callback belongs to its login

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire: nothing extra is sent — a
stale callback simply drops instead of landing, and the
name asks it would have made on the new connect never
happen.

## Survey

Step 862's candidate verified, and one wider: the media
playback command sits beside parcel properties/media with
the same shape, so eleven callbacks, none judging which
login they belonged to.

- `onMoneyBalance` judged nothing: an old reply replaced
  the fresh login's emptied balance, joined its restored
  ledger and persisted that ledger under the *new* agent,
  cleared its balance-refresh clock/status, classified
  against (and could consume) its pending buy / object-pay
  / payment, stood its pay notices, and asked for payer /
  object / group / ledger-counterpart names through
  `regionConnect` — after a re-login the *new* connect.
- `onTeleportStart` / `onTeleportProgress` judged nothing
  and wrote the teleport status line.
- `onTeleportFailed` judged nothing, wrote the failure
  status, and consumed the fresh login's pending resident
  teleport (naming the failure on its open IM thread).
- `onTeleportLocal` judged nothing: it recorded an arrival
  in the fresh login's restored teleport history — named
  with the *new* connect's region — persisted it under the
  new agent, wrote ARRIVED, and consumed its pending
  resident teleport.
- `onMuteListSeeded` judged nothing and merged the old
  login's grid mutes into the fresh login's emptied mute
  set and name maps, dropping its queued dialogs /
  questions / lures / offers / group sessions and
  persisting the dropped group/offer/friend logs under
  the new agent.
- `onTaskInventory` / `onTaskInventoryFailed` judged only
  the object id (for the in-flight/status clears; the
  contents-cache join itself was unconditional), so an old
  list/failure landed in the emptied cache and could
  consume a same-object fetch the new login had just
  started.
- `onScriptRunning` judged only the script/object ids, so
  it could set the badge and clear a STARTING/STOPPING/
  RESETTING line for the same script open in the new
  login.
- `onSoundEvent` judged nothing and played the old
  region's sound in the fresh login.
- `onMediaPlayback` judged nothing and carried the old
  parcel's commanded playback (PLAY/PAUSE/STOP) onto the
  new login's parcel media.

Surveyed beside them and left untouched, verified safe:
`onParcelProperties` / `onParcelMedia` carry no old data —
each only posts a re-plan, and `applyParcelMusic` re-reads
the *current* connect's parcel/media/playback and its
connected state, so a stale trigger lands nothing of the
old login's. The five directory search replies likewise
stand (step 860: random query id against pendings a fresh
login clears). With this step every connect callback is
either entry-judged or verified to judge/re-read its way
safe.

That is reachable across a re-login: a fresh login empties
the balance, pendings, mute set, contents cache and script
badge, restores its own ledger and teleport history, and
stops the sounds/music, but only launches the old connect's
`logout()`, which sends LogoutRequest and waits up to 5 s
for the LogoutReply with the old circuit still collecting
(disconnect happens after the wait). Inside that window
the old login's world traffic still dispatched into the
new login's state.

## Fix

- The same `connectCallbackLandingStands` judge as steps
  856–862 (captured login generation still current AND the
  session still the captured agent; the predicate's KDoc
  now names the world callbacks too).
- Each of the eleven callbacks judges at entry, before any
  side effect (balance/ledger write, classification, status
  write, pending consume, history record, mute merge,
  cache join, badge write, sound play, media command, UI
  post), and drops whole via a named lambda label when
  stale. The existing id checks stand behind the judge.
- No UI-thread re-judge: the entry judge already keeps a
  stale callback from posting at all — the writes
  themselves are entry-judged, like steps 857–862.
- The record harness segment boundaries and its
  money-balance stand-check moved to the new labels and
  now assert the judge is present.

## Verify

Harness section 917 (`tools/ProbeHarnessWorldLanding.kt`),
10 checks: all eleven callbacks present and judged at
entry with generation + agent inputs, the entry judge
precedes each primary effect, the ledger/history persists
and pay classification, the pending consumes and refresh
clock, the name asks and UI posts; stale entries drop via
their labels; parcel properties/media stand unjudged as
current-connect re-reads; exactly one entry judge per
callback; the predicate is defined, imported, and its KDoc
names this step. Whole `verify.sh` results and remote shas
in the session note. UNVERIFIED-ON-DEVICE.

## Next

First Quest run: re-login (ideally as a different account,
then again as the same account), then have the old session
receive a money-balance reply, teleport start/progress/
failure/local landing, mute-list seed, task-inventory,
script-running, sound and media-playback traffic before
its logout reply lands — the new login's balance, ledger,
history, mutes, caches, status and media stay its own,
and no name ask sends on its connect.
Candidate: the connect-callback survey is complete; next
survey the remaining scope-launched activity landings
outside the connect callbacks for any judging neither
identity nor generation. Layer 2 still base-blocked.

## Landing

Step landed Dec 26, 2026: remote
b16d86e34455bfefa2a1be38a8b2674234c62da5, tree
673905d87a23209f1b772995604ab9e659f070ea verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: whole `verify.sh` run — harness section 917
all 10 PASS (9685 total), Android compile passed,
native 127 expected (NDK gone).
UNVERIFIED-ON-DEVICE.
