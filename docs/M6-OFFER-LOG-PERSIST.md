# M6 step 162 — the offer logs persist per account across logins from VR

Dec 9, 2026 (remote e822cc26). The step-153/154 shape for the three
durable decision logs: the step-8 / step-10 / step-51 rule
cleared the inventory-offer, friendship-offer and
group-invitation logs on every fresh login, so a returning
account's offer, friend and invite views started empty — the
same since-login limit the nearby-chat log carried before
step 153, and the same answer. The source that exists and
is verifiable now is the shell's own prior sessions: the
three logs persist on-device per account and merge back on
a fresh login, so a returning account's offer views reach
back past this login while a new account still starts
empty. Still UNVERIFIED-ON-DEVICE: first run on a Quest.

## What landed

- The pure-Kotlin store
  (`quest/xr/VrOfferLogStore.kt`):
  `serializeOfferLog` / `parseOfferEntries` /
  `restoredOfferLog`, `serializeFriendLog` /
  `parseFriendEntries` / `restoredFriendLog` and
  `serializeGroupInviteLog` / `parseGroupInviteEntries` /
  `restoredGroupInviteLog` over the logs' own line format —
  the chat store's `|`-separated shape, one line per entry,
  arrival order (oldest first — the order IS the log, so
  nothing is re-sorted on load):
  - Offer: `sessionId | fromId | fromName (base64) | text
    (base64) | assetType | objectId | isTaskOffer | bucket
    (base64) | answer` — nine fields.
  - Friend: `sessionId | fromId | fromName (base64) | text
    (base64) | answer` — five fields.
  - Invite: `sessionId | groupId | fromName (base64) | text
    (base64) | fee | roleId | transactionId | offline |
    answer` — nine fields.
  - The ids ride bare (a UUID has no `|` in it), the names
    and the texts base64'd because either can carry the
    separator and newlines (a chat text can carry anything;
    the Llsd.kt base64 idiom), the bucket base64'd because
    it is raw bytes the answer echoes back verbatim. A null
    id (the offer's object id, the invite's role id /
    transaction id) rides as an empty field — the zero UUID
    is a real id, so it never stands for null. The answer
    rides as its enum name.
- The restore keeps what the answer needs: the answer state
  stands — an answered entry restored is still answered, so
  a re-delivered offer for that session is dropped by the
  log's appendIncoming and the answer can never be sent
  twice — and the unanswered count stays live. The chat
  store starts a restored log read because its lines are
  history; a restored offer is not history, it is an open
  decision, and the badge is the count of decisions still
  waiting. The latest pointer stands at the last stored
  entry, so the flat status line still names the newest
  waiting offer on a fresh login. The views stay closed on
  a fresh login: the log restores, the view does not reopen.
- The bounds: each log keeps its model's cap (20 entries),
  the store keeping the newest 20 and the parse capping
  like the serialize, so a file that grew past the cap
  still loads bounded. An offline invitation's key is its
  group id (the log key, not the transaction id), so the
  restore carries it exactly as the log keyed it.
- The activity wiring (`QuestVrActivity.kt`): the
  `OFFER_LOG_PREFS` / `FRIEND_LOG_PREFS` /
  `GROUP_INVITE_LOG_PREFS` per-account stores
  (`linkpoint_quest_offer_log` /
  `linkpoint_quest_friend_log` /
  `linkpoint_quest_group_invite_log`, keyed by agent id,
  the mute cache's idiom) with `loadOfferLogExternal` /
  `saveOfferLogExternal` / `loadFriendLogExternal` /
  `saveFriendLogExternal` / `loadGroupInviteLogExternal` /
  `saveGroupInviteLogExternal` beside the chat log's (step
  153) — the fresh-login reset now restoring the three
  logs instead of starting empty, and all three written
  through on every append, every answer, and every drop
  (a resident mute, a seeded mute — a dropped offer must
  not resurrect on the next login). The mute seed still
  drops a muted resident's restored offers the same frame
  it lands, the step-36/53 rule, and the store is written
  through on that drop too.

## What is NOT here

- No wire change, no trunk file changed, so no SEAM entry
  is owed. The grid sends nothing new; the store is the
  shell's own prior sessions, the step-148 source.
- No lure persist: teleport lures stay session-only, by
  design, not by omission. A lure is a live invitation to
  teleport to where the offerer is right now — after a
  logout the offerer's teleport session is gone, so a
  restored lure would offer an answer the grid can no
  longer honor. The teleport-request log stays
  session-only with it, the same live shape the other way
  round.
- No offer / friend / invite export: the logs live
  on-device only, the same as the ledger's store and the
  chat log's before steps 160/161. Exporting them is a
  later chunk on the export model — and unlike chat there
  is no flat-viewer export format for them to verify
  against, so it waits on its own format decision.
- No cross-account read: the key is this login's agent
  id, so another account's decisions can never ride along
  — the same rule the ledger, the mute cache and the chat
  log carry.
- No save on group naming: an invitation named by the
  group-profile lookup is not re-written to the store
  until its next append — the name is re-resolved from
  the grid on every login anyway, so a restored invite
  still names its group within the login.
- No invite drop on resident mute: group invitations are
  NOT filtered by the resident mute (the step-53 rule —
  the invitation carries the inviter's name only, never
  their id), so a restored invitation from a resident
  muted since stands until answered or dismissed, like a
  live one.
- First run on a Quest.

## Verification

Harness section 216 (19 checks, 2941 total): the stores
(the offer round-trip keeping every field — session and
sender ids, name and text carrying `|` and newlines, the
asset type, the object id, the task flag, the bucket
bytes, a DECLINED answer; a null object id riding as an
empty field; the parses dropping malformed lines — short
line, an id that is not a UUID, an unparseable int, an
unparseable boolean, unparseable base64, an unknown
answer name — and keeping the good ones; empty / blank
text parsing to nothing and an empty log serializing to
nothing; the 20-entry caps on serialize and on parse,
newest kept; the friend round-trip — five fields, an
ACCEPTED answer — and its drops and cap; the invite
round-trip — nine fields, the fee, the role id, and an
offline invitation with a null role id, a null
transaction id and offline true — and its drops and
cap), the restores (the entries standing with the answer
states, the latest pointer on the last entry and the
unanswered count live; a re-delivered offer for a
restored answered session dropped — inventory, friend
and invite, the offline invite dropped by its group key
— so the answer stands across logins; a re-offer for a
restored unanswered session refreshing it, still
pending). The Android compile + NDK compile + host
probes + M2 verify ride `verify.sh`, as usual. Verify
took four runs: run 1 was killed by a runtime restart
mid-Android-compile — the harness had already passed
2941 with 0 failures, the log ending at the compile
header; run 2 failed on one pre-existing check in code
this step never touched ("connect creates the texture
fetcher over GetTexture and disconnect clears it" — a
6 s poll for the async caps fetch, the step-159
TeleportFinish flake's shape, load-sensitive, not a
regression); run 3 reached the Android compile and
failed on my own missing import — the activity imports
its store functions explicitly and the twelve new ones
were never added (the harness imports had been); run 4,
with the imports added and no other change, exit 0,
"M2 verify OK", first complete pass.

## Still owed

- First run on a Quest.
- The Asset Blacklist, per-account and persisted, only if Joe
  wants it (step-150 doc).
- The verify.sh header's step-161 clause — backfilled in
  this step's commit (the step-161 session note's owed
  item: the header still ended at the step-160 clause).

## Next

Unlisted — a returning account's offer, friend and invite
views now reach back past this login, like the
conversation logs; the next genuinely workable M6 piece is
the next run's call.
