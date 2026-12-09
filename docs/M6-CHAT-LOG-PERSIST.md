# M6 step 153 — the nearby-chat log persists per account across logins from VR

Dec 9, 2026 (remote f8e56ea1). The step-148 ledger's shape for
chat: the step-1 log records only what this login's
simulator feed reports, so a fresh login started empty —
the coverage the design names as since-login by protocol
necessity (the viewer protocol serves no grid history on
any grid, and full history lives only on the account
website, behind a web login the viewer never performs).
The source that exists and is verifiable now is the
shell's own prior sessions: the chat log persists
on-device per account and merges back on a fresh login,
so a returning account's chat panel reaches back past
this login while a new account still starts empty. Still
UNVERIFIED-ON-DEVICE: first run on a Quest.

## What landed

- The pure-Kotlin store (`quest/xr/VrChatLogStore.kt`):
  `serializeChatLine` / `serializeChatLines` /
  `parseChatLines` over the log's own line format — four
  `|`-separated fields per line, arrival order (oldest
  first — the order IS the log, so unlike the ledger
  nothing is re-sorted on load): sender (base64) | text
  (base64) | kind | own — the sender and the text both
  base64'd because either can carry the separator and
  newlines (a chat text can carry anything; the Llsd.kt
  base64 idiom). The kind rides as its enum name; the
  unread count is NOT a field. `CHAT_LOG_STORE_CAP` is
  `CHAT_MAX_LINES` (50): the store keeps the newest 50
  lines per account, the log's own cap.
- `restoredChatLog` (same file): a stored log back into a
  live log — the lines stand in arrival order, the unread
  count starts at zero. Lines from a prior session are
  history, never a badge: a fresh login must not badge
  stale chat. The echo dedup still holds on the restored
  log: an echo arriving for a restored own last line is
  dropped by `VrChatLog.appendIncoming`, because the send
  was already logged before the login ended.
- The activity wiring (`QuestVrActivity.kt`): the
  `CHAT_LOG_PREFS` per-account store (`linkpoint_quest_chat_log`,
  keyed by agent id, the mute cache's idiom) with
  `loadChatLogExternal` / `saveChatLogExternal` beside the
  ledger's (step 148) — the fresh-login reset now restores
  this login's own prior lines instead of starting empty,
  and the log is written through on every append: the own
  send in `sendChatDraft` and the incoming line in the
  `onChat` callback, the ledger's write-through idiom
  (step 148), so a crash loses nothing and the next login
  re-reads exactly what this one recorded. The IM log,
  the group log and the typing presence keep the
  step-1 fresh-conversation rule — only the nearby-chat
  log persists; a per-thread IM history is a later chunk
  if the wearer wants it.

## What is NOT here

- No wire change, no trunk file changed, so no SEAM entry
  is owed. The grid sends nothing new; the store is the
  shell's own prior sessions, the step-148 source.
- No IM / group history: the threads and the sessions
  still clear on a fresh login (their step-3 / step-5
  rule, unchanged). Persisting them is the same shape —
  one store per log — if the wearer wants it.
- Chat export, closed by step 160 (docs/M6-CHAT-EXPORT.md):
  the log now leaves the headset as a plain-text file in
  the flat viewer's own format, from the SAVE button on
  the chat view.
- No unread restore: the unread count is deliberately
  not stored. A returning account's panel shows its
  history with no badge until new lines arrive.
- No cross-account read: the key is this login's agent
  id, so another account's conversation can never ride
  along — the same rule the ledger and the mute cache
  carry.
- First run on a Quest.

## Verification

Harness section 207 (9 checks, 2824 total): the store
(the round-trip keeping every field — sender and text
carrying `|` and newlines, all five kinds, own true and
false; the parse dropping malformed lines — short line,
unknown kind name, unparseable boolean, unparseable
base64 — and keeping the good ones; empty / blank text
parsing to nothing and an empty list serializing to
nothing; serialize + parse keeping only the newest 50,
the oldest dropped; the parse keeping arrival order,
never re-sorting; a system line round-tripping), the
restore (the lines standing with unread 0; a restored
log still dropping our own echo — the simulator's echo
of a send logged before the login ended; a 55-line
restore capping at 50).

## Still owed

- First run on a Quest.
- The Asset Blacklist, per-account and persisted, only if Joe
  wants it (step-150 doc).

## Next

Unlisted — a returning account's nearby-chat log now
reaches back past this login; the next genuinely workable
M6 piece is the next run's call.
