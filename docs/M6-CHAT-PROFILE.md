# M6 step 172 — open a resident's profile from a chat line

Dec 9, 2026 (remote 75f3e021bce36e45cf8c8ab3b20e9224c4db7df0). The chat view was the one place a resident could
speak without the wearer reaching them: the IM thread view has
its PROFILE button (step 46), a radar row opens the speaker's
thread (step 27), a members-list row opens the member's profile
(step 67) — but a chat line was read-only, so a stranger
speaking in local chat stayed a name with nowhere to go. A tap
on a line now opens the speaker's profile over the chat view,
BACK returning to the chat underneath it. Still
UNVERIFIED-ON-DEVICE: first run on a Quest.

## How it works

The line carries the speaker. `ChatLine` gains `senderId:
UUID? = null` (the default keeps every existing construction
compiling), stamped at append: `appendIncoming` takes the
wire's `sourceId` for a resident's line only, and `appendOwn`
takes the caller's agent id, so an own line opens our own
profile on a tap, like any resident's line. `profileId` is the
id a tap opens, or null: no id, or the zero UUID a simulator
system line carries — never a profile request for nobody.

The resident-only rule is the wire's sourceType table: 0
system, 1 agent, 2 object. Proven from the base in this
workspace, not from memory: linkpoint-base
`ViewerSession.chatMuted` reads sourceType 0 as system ("System
chat (type 0) is never suppressed"), mutes type 1 by its
source id, and mutes type 2 by its source id or its owner id —
and the same file's `sourceType == 2` branch names the object
kind. An object's line and a system line carry no id, so their
taps stay read-only: no useless profile request goes out for a
scripted object, and no "COULD NOT LOAD" greets the wearer for
one.

The store carries the id as a sixth field, bare (empty when the
line has none): `sender|text|kind|own|atEpochMs|senderId`. A
store written before this step carries five fields, whose lines
still read with a null id — a tap on one is read-only — and a
four-field store still reads with atEpochMs 0 and a null id. A
sixth field that is neither empty nor a UUID drops the line,
like any malformed field. The export does not change: it
formats lines, never ids.

The row hit is `ChatPanelLayout.chatLineAt`: the visible slice
the pixels provider passes (oldest first, at most eight — the
scrollback page), drawn top-aligned in the log area, one row
each. The ninth row never holds a line — the paging row while
the log spans more than one page, empty space otherwise — so a
click there reads null, and the scrollback check, which the
activity runs first, owns it. A click past the slice, outside
the log area, or non-finite reads null, never a crash.

The activity's chat dispatch checks the line tap after the
scrollback paging row and before `itemAt`, which would read
the whole log area as LOG: a tap on a line with a resident id
opens the step-46 profile over the chat view (the profile
branch already sits over every view in the pixels provider and
the click dispatch, so BACK returns to the chat underneath,
exactly like over the IM thread); a tap on a line without one
does nothing. The slice is the pixels provider's own
(`chatPageRows(chatLog.lines, chatPage)`), so the tap always
lands on the line the wearer sees — including on an older
scrollback page.

## What changed

- `app/src/main/kotlin/app/linkpoint/quest/xr/VrChat.kt`:
  `ChatLine.senderId` + `profileId`, the `sourceType == 1`
  stamp in `appendIncoming`, the `ownAgentId` parameter on
  `appendOwn`.
- `app/src/main/kotlin/app/linkpoint/quest/xr/VrChatLogStore.kt`:
  the sixth field, the five- and four-field legacy reads, the
  malformed-sixth-field drop.
- `app/src/main/kotlin/app/linkpoint/quest/xr/VrChatPanel.kt`:
  `ChatPanelLayout.chatLineAt`.
- `app/src/main/kotlin/app/linkpoint/quest/QuestVrActivity.kt`:
  `appendOwn` passing `viewerSession?.agentUuid`, the line
  tap in the chat dispatch.
- `tools/ProbeHarness.kt`: section 226 (15 checks).
- `hidden_files/verify.sh`: the step-172 header note (local-only, never committed).

No new wire, no trunk file changed, so no SEAM entry is owed.

## What is NOT here

- A profile tap on the group session view's lines: its
  `GroupLine`s carry no sender id, and the session view
  already has LEAVE / MUTE for the group itself — a
  speaker's profile from a group line is a later chunk on
  this step's model, if the wearer wants it.
- A profile tap on the IM thread view's lines: the thread
  already has its PROFILE button for the peer, and every
  line in it is the peer's or ours — there is nobody else
  to open.
- No hover state on the log rows: the tap is the affordance,
  the same as the radar rows and the friends-list rows, which
  draw no hover outline either.
- First run on a Quest.

## Verification

Harness section 226 (15 checks, harness 3101 total): the model
(the agent line stamps its source id, the object and system
lines carry none, the own line carries the passed id and none
without it, `profileId` standing for a resident line and null
for no id and for the zero UUID); the store (the six-field
round-trip keeping the id, the five-field legacy line reading
with a null id and its arrival time, the four-field legacy line
reading with a null id and atEpochMs 0, an empty sixth field
reading as no id, a bad sixth field dropping the line); the
hit test (the line at each row's centre, oldest first, null on
the ninth row, null past the slice, null outside the log area,
null for a non-finite click, null on every row of an empty
slice); and the dispatch rule pinned at the model (only a line
whose `profileId` stands opens anything). The Android compile
+ NDK compile + host probes + M2 verify ride `verify.sh`, as
usual. First run on a Quest is still owed.

## Still owed

- First run on a Quest.
- A profile tap on the group session view's lines (the named
  later chunk above).
- The Asset Blacklist, per-account and persisted, only if Joe
  wants it (step-150 doc).

## Next

Unlisted — a resident speaking in local chat is now one tap
from their profile; the next genuinely workable M6 piece is
the next run's call.
