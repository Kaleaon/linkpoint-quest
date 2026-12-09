# M6 step 173 — open a resident's profile from a group-session line

Dec 9, 2026 (remote 94174f9b28470b49e788b4f60d02f61ef67f49d6). The group session view was the one place a
resident could speak without the wearer reaching them: the
chat view gained its line tap as step 172, the IM thread view
has its PROFILE button (step 46), a radar row opens the
speaker's thread (step 27), a members-list row opens the
member's profile (step 67) — but a group line was read-only,
so a stranger speaking in group chat stayed a name with
nowhere to go. A tap on a line now opens the speaker's profile
over the session view, BACK returning to the session
underneath it. Still UNVERIFIED-ON-DEVICE: first run on a
Quest.

## How it works

The line carries the speaker. `GroupLine` gains `senderId:
UUID? = null` (the default keeps every existing construction
compiling), stamped at append: `appendIncoming` takes the
wire's `fromAgentId`, and `appendOwn` takes the caller's agent
id, so an own line opens our own profile on a tap, like any
resident's line. `profileId` is the id a tap opens, or null:
no id, or the zero UUID — never a profile request for nobody.

There is no sourceType to consult here, and none is needed.
Public chat needed one because a ChatFromSimulator line can
come from a resident, an object, or the simulator itself
(step 172, sourceType 1 / 2 / 0). A group session message is
different: the wire is ImprovedInstantMessage dialog 17, and
the base's own `ViewerSession.onInstantMessage` proves the
shape — object IMs ride their own dialog 19 (`ChatKind
.OBJECT_IM`), never 17, and the step-5 filter already drops
every non-17 dialog before a line exists. A dialog-17 message
is a resident speaking to the group, so the wire's
`fromAgentId` is the speaker, ours included. The zero-UUID
guard in `profileId` still stands for a pathological id.

The store carries the id as an eighth field, bare (empty when
the line has none): `sessionId|groupId|groupName|sender|
text|own|atEpochMs|senderId`. A store written before this step
carries seven fields, whose lines still read with a null id —
a tap on one is read-only — and a six-field store (before
step 161) still reads with atEpochMs 0 and a null id. An
eighth field that is neither empty nor a UUID drops the line,
like any malformed field. The export does not change: it
formats lines, never ids.

The session view renders through the chat rasterizer, so the
line crosses as a `ChatLine`: `GroupLine.toChatLine()` carries
the name, the text, the kind (always SAY — a group line has no
whisper / shout / emote shape of its own), the own mark, the
arrival time, and the speaker's id. The renderer uses the same
conversion, so the pixels and the hit test can never drift:
the activity's group-session dispatch maps the pixels
provider's own slice (`chatPageRows(session.lines, groupPage)`)
through `toChatLine()` and reads it with the chat view's own
`ChatPanelLayout.chatLineAt` — the ninth row never holds a
line, the scrollback check (which the dispatch runs first)
owns it, a click past the slice, outside the log area, or
non-finite reads null, never a crash.

The activity's group-session dispatch checks the line tap
after the scrollback paging row and before `itemAt`, which
would read the whole log area as LOG: a tap on a line with a
resident id opens the step-46 profile over the session view
(the profile branch already sits over every view in the pixels
provider and the click dispatch, so BACK returns to the
session underneath, exactly like over the chat view); a tap
on a line without one does nothing. The slice is the pixels
provider's own, so the tap always lands on the line the wearer
sees — including on an older scrollback page.

## What changed

- `app/src/main/kotlin/app/linkpoint/quest/xr/VrGroupSession.kt`:
  `GroupLine.senderId` + `profileId`, the `fromAgentId`
  stamp in `appendIncoming`, the `ownAgentId` parameter on
  `appendOwn` (session + log), `GroupLine.toChatLine()`.
- `app/src/main/kotlin/app/linkpoint/quest/xr/VrImGroupLogStore.kt`:
  the eighth field, the seven- and six-field legacy reads,
  the malformed-eighth-field drop, `restoredGroupLog`
  carrying the id into the live lines.
- `app/src/main/kotlin/app/linkpoint/quest/xr/VrGroupPanel.kt`:
  the session-view renderer crossing through `toChatLine()`.
- `app/src/main/kotlin/app/linkpoint/quest/QuestVrActivity.kt`:
  `appendOwn` passing `viewerSession?.agentUuid`, the line
  tap in the group-session dispatch.
- `docs/M6-CHAT-PROFILE.md`: the group-session chunk it named
  as later now points here.
- `docs/M6-IM-GROUP-EXPORT.md`: the store's eighth field.
- `tools/ProbeHarness.kt`: section 227 (12 checks).
- `hidden_files/verify.sh`: the step-173 header note (local-only, never committed).

No new wire, no trunk file changed, so no SEAM entry is owed.

## What is NOT here

- A profile tap on the IM thread view's lines: the thread
  already has its PROFILE button for the peer, and every
  line in it is the peer's or ours — there is nobody else
  to open.
- No hover state on the log rows: the tap is the affordance,
  the same as the radar rows and the friends-list rows, which
  draw no hover outline either.
- First run on a Quest.

## Verification

Harness section 227 (12 checks, harness 3113 total): the model
(the incoming line stamps the speaker's fromAgentId and an own
one carries our id, the own send carries the passed id and none
without it, `profileId` standing for a resident line and null
for no id and for the zero UUID); the store (the eight-field
round-trip keeping the id, the seven-field legacy line reading
with a null id and its arrival time, the six-field legacy line
reading with a null id and atEpochMs 0, an empty eighth field
reading as no id, a bad eighth field dropping the line); the
crossing (`toChatLine` carrying the id, the text and the own
mark; a restored group log keeping the sender ids its lines
arrived with; `chatLineAt` on the mapped session slice
returning the line at each row's centre, oldest first, with
`profileId` standing); and the dispatch rule pinned at the
model (only a line whose `profileId` stands opens anything).
The Android compile + NDK compile + host probes + M2 verify
ride `verify.sh`, as usual. First run on a Quest is still owed.

## Still owed

- First run on a Quest.
- The Asset Blacklist, per-account and persisted, only if Joe
  wants it (step-150 doc).

## Next

Unlisted — a resident speaking in group chat is now one tap
from their profile; the next genuinely workable M6 piece is
the next run's call.
