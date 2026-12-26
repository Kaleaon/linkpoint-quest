# M6 step 857 — a message feed belongs to its login

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire: nothing extra is sent — a
stale feed simply drops instead of landing, and the group
name ask it would have made on the new connect never
happens.

## Survey

Step 856's candidate verified. The region connect's
message feeds — `onChat`, `onInstantMessage`,
`onGroupMessage`, `onTyping` — judged nothing. They append
to the activity's chat / IM / group logs, write each log
through to its per-account store keyed by the *current*
session's agent id (`saveChatLogExternal` /
`saveImLogExternal` / `saveGroupLogExternal`), clear typing
on an IM, ask for unnamed groups' names, and note typing
presence.

That is reachable across a re-login: a fresh login
restores its own per-account logs (steps 153/154) and
clears typing, replaces `regionConnect` wholesale, but
only launches the old one's `logout()`, which sends
LogoutRequest and waits up to 5 s for the LogoutReply with
the old circuit still collecting (disconnect happens
after the wait). Inside that window the old login's chat,
IM, or group line still dispatched — appending to the new
login's restored log and persisting it under the new
agent, so one account's conversation landed in another
account's stored history. Its group line also asked the
*new* connect (`regionConnect?.requestGroupNames`) to
resolve the old session's groups, its IM cleared the new
login's typing presence, and its typing notice stood in
the new conversation.

## Fix

- The same `connectCallbackLandingStands` judge as step
  856 (captured login generation still current AND the
  session still the captured agent; the predicate's KDoc
  now names the feeds too).
- Each of the four feeds judges at entry, before any side
  effect (append, persist, name ask, typing clear/note),
  and drops whole via a named lambda label when stale.
- No UI-thread re-judge: the feeds' only post is a bare
  `renderStatus()` re-read of current state, which a stale
  post renders harmlessly — the append itself is
  entry-judged, like step 856's follow cancel and sound
  stops.

## Verify

Harness section 911 (`tools/ProbeHarnessFeedLanding.kt`),
10 checks: all four feeds present and judged at entry
with generation + agent inputs, the entry judge precedes
each append / typing note, each per-account persist, the
group name ask, the IM typing clear, and the status post;
stale entries drop via their labels; exactly one entry
judge per feed; the predicate is defined and imported.
Whole `verify.sh` results and remote shas in the session
note. UNVERIFIED-ON-DEVICE.

## Next

First Quest run: re-login (ideally as a different
account), then have the old session receive chat / IM /
group traffic before its logout reply lands — the new
login's logs, stored history, and typing stay its own.
Candidate: the connect's remaining callbacks in the same
logout window (group names / agent group data, offers,
friendship, presence), and the covenant / parcel-access
status clears, which judge only their surface being open.
Layer 2 still base-blocked.

## Landing

Step landed Dec 26, 2026: remote
7bd7a6b6082c3de3b4ffe416426a605d514a444e, tree
0a496304f6c89ab2fa4e1eee6a7b3456fd4f5981 verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: whole `verify.sh` run — harness section 911
all 10 PASS (9625 total; two earlier runs each hit
one unrelated connect flake — texture fetcher, then
GetMesh fallback — with section 911 passing in both),
Android compile stage passed (reached native),
native 127 expected (NDK gone).
UNVERIFIED-ON-DEVICE.
