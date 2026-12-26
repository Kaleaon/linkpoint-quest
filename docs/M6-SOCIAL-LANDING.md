# M6 step 858 — a social callback belongs to its login

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire: nothing extra is sent — a
stale callback simply drops instead of landing, and the
name lookups it would have made on the new connect never
happen.

## Survey

Step 857's candidate verified. The region connect's social
callbacks — `onGroupNames`, `onAgentGroupData`,
`onGroupListing`, `onCoarseLocations`, `onInventoryOffer`,
`onFriendshipOffer`, `onFriendshipAnswer`, `onOnlineStatus`,
`onFriendshipTerminated`, `onFriendRightsChanged` — judged
nothing. They rename group sessions, replace the membership
list wholesale (and clear the active-group tag), merge
profile-listing flags, stand the coarse radar, append to the
offer / friend logs and write each through to its per-account
store keyed by the *current* session's agent id
(`saveOfferLogExternal` / `saveFriendLogExternal`), join and
remove friends, merge presence and rights (re-seeding or
closing the rights editor), stand the answer / removed
notices, and ask the current connect to resolve names.

One part was already partly safe: `onAgentGroupData` checks
the data's agent id against the current session, so a
different account's list already dropped. That check names
no login generation, though — a same-account re-login still
let the old list replace the new membership and clear its
tag. The other nine had no check at all (the offers' mute
guard reads the current session, which after a re-login is
the new login's mute list judging the old login's offer).

That is reachable across a re-login: a fresh login restores
its own per-account group / offer / friend logs, replaces the
friends list from the login reply, and clears membership, the
coarse list, the notices and the rights editor, but only
launches the old connect's `logout()`, which sends
LogoutRequest and waits up to 5 s for the LogoutReply with
the old circuit still collecting (disconnect happens after
the wait). Inside that window the old login's social traffic
still dispatched — one account's offers persisted into
another account's stored history, its presence and rights
merged into the new friends list, its coarse locations stood
as the new radar, and its unresolved ids asked the *new*
connect (`regionConnect?.resolveDisplayNames`) to resolve
the old session's residents.

## Fix

- The same `connectCallbackLandingStands` judge as steps
  856/857 (captured login generation still current AND the
  session still the captured agent; the predicate's KDoc
  now names the social callbacks too).
- Each of the ten callbacks judges at entry, before any
  side effect (rename, replace, append, persist, merge,
  notice, name ask), and drops whole via a named lambda
  label when stale.
- No UI-thread re-judge: the callbacks' only post is a bare
  `renderStatus()` re-read of current state, which a stale
  post renders harmlessly — the writes themselves are
  entry-judged, like step 857's appends.

## Verify

Harness section 912 (`tools/ProbeHarnessSocialLanding.kt`),
10 checks: all ten callbacks present and judged at entry
with generation + agent inputs, the entry judge precedes
each primary effect, each per-account persist, the
membership replace and tag clear, the new-connect name
asks, the notices and rights-editor writes, and the status
post; stale entries drop via their labels; exactly one
entry judge per callback; the predicate is defined,
imported, and its KDoc names this step. Whole `verify.sh`
results and remote shas in the session note.
UNVERIFIED-ON-DEVICE.

## Next

First Quest run: re-login (ideally as a different account,
then again as the same account), then have the old session
receive group / offer / friendship / presence traffic before
its logout reply lands — the new login's membership, logs,
stored history, friends and radar stay its own. Candidate:
the connect's remaining callbacks in the same logout window
(chat-session invite / start / event replies and force-close,
group invite, leave / joined / ejected / invite responses,
search replies), and the covenant / parcel-access status
clears, which judge only their surface being open. Layer 2
still base-blocked.

## Landing

Step landed Dec 26, 2026: remote
eeab8f307450dfb263c9094ac68cbe04b8e423ca, tree
02f823d78070443e54be59cf2aad5f3a83ff0e54 verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: whole `verify.sh` run — harness section 912
all 10 PASS (9635 total), Android compile stage
passed (reached native), native 127 expected
(NDK gone).
UNVERIFIED-ON-DEVICE.
