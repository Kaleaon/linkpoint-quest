# M6 step 859 — a group callback belongs to its login

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire: nothing extra is sent — a
stale callback simply drops instead of landing, and the
rejoin / profile ask it would have made on the new connect
never happen.

## Survey

Step 858's candidate verified. The region connect's group
callbacks — `onChatSessionInvite`, `onChatSessionStartReply`,
`onChatSessionEventReply`, `onForceCloseChatSession`,
`onGroupInvite`, `onLeaveGroupReply`, `onGroupJoined`,
`onGroupMemberEjected`, `onInviteGroupResponse` — judged
nothing. They append to the chat-invite and group-invite
logs (the latter written through to its per-account store
keyed by the *current* session's agent id), rewrite the
group log on a start reply / force-close / leave and persist
it the same way, clear typing, ask the dataserver for an
invited group's profile, drop membership / members / views
on a leave or eject, stand the status lines and notices,
and stash an invite response for the frame tick to apply.

Two shapes were worse than a stale write. An event reply
whose session the grid dropped re-joins the group chat
through `regionConnect?.openGroupChat(...)` — after a
re-login that is the *new* login's connect, so the old
login's traffic could send on the new session. And the
leave / joined / ejected replies were matched only against
an in-flight id (`leavingGroupId` / `joiningGroupId` /
`ejectingMember`): a fresh login clears the leave and eject
arms, but if the new login starts its own same-group action
inside the window, the old reply consumes it and lands its
outcome as the new action's.

That is reachable across a re-login: a fresh login restores
its own per-account group and group-invite logs, empties the
chat-invite log, and clears the leave / eject arms, but only
launches the old connect's `logout()`, which sends
LogoutRequest and waits up to 5 s for the LogoutReply with
the old circuit still collecting (disconnect happens after
the wait). Inside that window the old login's group traffic
still dispatched — one account's invitations persisted into
another account's stored history, its force-close dropped
the new login's session and cleared its typing, and its
event reply could rejoin a chat on the new connect.

## Fix

- The same `connectCallbackLandingStands` judge as steps
  856–858 (captured login generation still current AND the
  session still the captured agent; the predicate's KDoc
  now names the group callbacks too).
- Each of the nine callbacks judges at entry, before any
  side effect (append, rewrite, persist, typing clear,
  profile ask, rejoin send, in-flight match, stash), and
  drops whole via a named lambda label when stale.
- No UI-thread re-judge: the callbacks' only post is a bare
  `renderStatus()` re-read of current state, which a stale
  post renders harmlessly — the writes themselves are
  entry-judged, like steps 857/858. The invite response has
  no post at all; its stash is entry-judged.

## Verify

Harness section 913 (`tools/ProbeHarnessGroupLanding.kt`),
10 checks: all nine callbacks present and judged at entry
with generation + agent inputs, the entry judge precedes
each primary effect, each per-account persist, the rejoin
send on the current connect, the typing clear and profile
ask, the membership / member writes, and the status post;
stale entries drop via their labels; exactly one entry
judge per callback; the predicate is defined, imported, and
its KDoc names this step. The social harness's segment
boundaries moved to the new labels. Whole `verify.sh`
results and remote shas in the session note.
UNVERIFIED-ON-DEVICE.

## Next

First Quest run: re-login (ideally as a different account,
then again as the same account), then have the old session
receive group invitations / chat-session traffic before its
logout reply lands — the new login's logs, stored history,
membership and connect stay its own, and no rejoin sends on
it. Candidate: the connect's remaining callbacks in the
same logout window (search replies and their info replies,
teleport lure / request), and the covenant / parcel-access
status clears, which judge only their surface being open.
Layer 2 still base-blocked.

## Landing

Step landed Dec 26, 2026: remote
8bb7db218c4f76fe5b5a613d03c70dd1318e1b6b, tree
6365ea1effbdd93550092c2b0a4a4f2246a76889 verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: whole `verify.sh` run — harness section 913
all 10 PASS, one unrelated connect-timing flake
(connect auto re-enters on a region crossing);
compiled harness re-run 9645 PASS / 0 FAIL, Android
compile stage standalone passed, native 127
expected (NDK gone).
UNVERIFIED-ON-DEVICE.
