# M6 step 154 — the IM threads + group sessions persist per account across logins from VR

Dec 9, 2026 (remote 2f862fee). The step-153 shape for the other two
conversation logs: the step-3 / step-5 rule cleared the IM
threads and the group sessions on every fresh login, so a
returning account's IM view and group view started empty —
the same since-login limit the nearby-chat log carried
before step 153, and the same answer. The source that
exists and is verifiable now is the shell's own prior
sessions: the threads and the sessions persist on-device
per account and merge back on a fresh login, so a
returning account's IM and group panels reach back past
this login while a new account still starts empty. Still
UNVERIFIED-ON-DEVICE: first run on a Quest.

## What landed

- The pure-Kotlin store
  (`quest/xr/VrImGroupLogStore.kt`):
  `serializeImLog` / `parseImLines` / `restoredImLog` and
  `serializeGroupLog` / `parseGroupLines` /
  `restoredGroupLog` over the logs' own line format — the
  chat store's `|`-separated shape, one line per line,
  arrival order (oldest first — the order IS the log, so
  nothing is re-sorted on load):
  - IM: `peerId | peerName (base64) | sender (base64) |
    text (base64) | own` — five fields.
  - Group: `sessionId | groupId | groupName (base64) |
    sender (base64) | text (base64) | own` — six fields.
  - The ids ride bare (a UUID has no `|` in it), the
    names and the texts base64'd because either can carry
    the separator and newlines (a chat text can carry
    anything; the Llsd.kt base64 idiom). The unread count
    is NOT a field: a restored thread / session always
    starts read (unread 0) — lines from a prior session
    are history, never a badge, the step-153 rule.
- The bounds: each thread / session keeps its model's
  cap (50 lines), and the store keeps the newest-created
  20 threads / 20 sessions — the whole store stays
  bounded, and a thread created long ago that never spoke
  again is the one that drops first. A thread's peer name
  is the last line's peer name (the most current — the
  live log upgrades a nameless thread's name in place
  when a later message carries one); a session's group
  name the same (blank until the grid names it — the next
  AgentGroupDataUpdate re-names it anyway, so a restored
  blank name self-heals within the login).
- The echo dedup still holds on a restored log: an echo
  arriving for a restored own last line is dropped by
  `ImThread.appendIncoming` / `GroupSession
  .appendIncoming`, because the send was already logged
  before the login ended — the step-153 rule, for both
  logs.
- The activity wiring (`QuestVrActivity.kt`): the
  `IM_LOG_PREFS` / `GROUP_LOG_PREFS` per-account stores
  (`linkpoint_quest_im_log` /
  `linkpoint_quest_group_log`, keyed by agent id, the mute
  cache's idiom) with `loadImLogExternal` /
  `saveImLogExternal` / `loadGroupLogExternal` /
  `saveGroupLogExternal` beside the chat log's (step 153)
  — the fresh-login reset now restoring both logs instead
  of starting empty, and both logs written through on
  every append (the own send and the incoming line) and
  on every drop (a group leave, a group mute, a seeded
  mute — a session that left the log must not resurrect
  on the next login). The typing presence keeps the
  step-1 fresh-conversation rule — nobody is typing in a
  conversation that has not started yet.

## What is NOT here

- No wire change, no trunk file changed, so no SEAM entry
  is owed. The grid sends nothing new; the store is the
  shell's own prior sessions, the step-148 source.
- No IM / group export: the logs live on-device only, the
  same as the ledger's store and the chat log's. Exporting
  them is a later chunk (the flat viewer's plain-text
  export, cycle 340).
- No unread restore: the unread count is deliberately
  not stored. A returning account's panels show their
  history with no badge until new lines arrive.
- No cross-account read: the key is this login's agent
  id, so another account's conversation can never ride
  along — the same rule the ledger, the mute cache and
  the chat log carry.
- No save on group naming: a session named by
  AgentGroupDataUpdate is not re-written to the store
  until its next append — the name is re-resolved from
  the grid on every login anyway, so a restored blank
  name is corrected within the login.
- No thread drop on friend removal or resident mute:
  the IM thread with an ex-friend or a muted resident
  keeps its history — a mute is not an eraser (the step-53
  rule), and a removal drops the friend, not the
  conversation.
- First run on a Quest.

## Verification

Harness section 208 (17 checks, 2841 total): the stores
(the IM round-trip keeping every field — peer id and
name, sender and text carrying `|` and newlines, own
true and false, two threads; the group round-trip
keeping every field — session and group ids, group name,
sender and text, own true and false, two sessions, a
blank group name round-tripping as an empty field; the
parses dropping malformed lines — short line, an id that
is not a UUID, unparseable boolean, unparseable base64 —
and keeping the good ones; empty / blank text parsing
to nothing and an empty log serializing to nothing; the
per-thread / per-session 50-line caps; the 20-thread /
20-session caps, newest-created kept; the parse keeping
thread order and arrival order within each thread, never
re-sorting), the restores (the lines standing with unread
0 and the latest pointer on the last line's thread /
session; a restored log still dropping our own echo; the
restored thread name the latest line's peer name — a
nameless first line, a named second line; the restored
session name the latest line's group name — created
blank, named by the group list).

## Still owed

- First run on a Quest.
- The Asset Blacklist, per-account and persisted, only if Joe
  wants it (step-150 doc).

## Next

Unlisted — a returning account's IM threads and group
sessions now reach back past this login, like the
nearby-chat log; the next genuinely workable M6 piece is
the next run's call.
