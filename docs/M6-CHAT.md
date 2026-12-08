# M6 parity — in-world chat, steps 1–11: receive + log + send + panel view + composer + instant messages + IM thread view + reply composer + group sessions + group view + reply composer + group-name resolution + typing notices as presence in the IM thread view + inventory offers as their own accept/decline model + the offer view + ACCEPT / DECLINE buttons + friendship offers as their own accept/decline model + the friend view + ACCEPT / DECLINE buttons

Landed Dec 5, 2026. Step 1 host-verified by ProbeHarness
section 55 (20 checks, harness 942 total); step 2 by section 56
(15 checks, harness 957 total); step 3 by section 57 (19 checks,
harness 976 total); step 4 by section 58 (19 checks, harness 995
total); step 5 by section 59 (20 checks, harness 1015 total);
step 6 by section 60 (18 checks, harness 1033 total); step 7 by
section 61 (16 checks, harness 1049 total); step 8 by section
62 (17 checks, harness 1066 total); step 9 by section 63 (11 checks, harness 1077 total); step 10 by section
64 (17 checks, harness 1094 total); step 11 by section 65 (11 checks, harness 1105 total).
Still UNVERIFIED-ON-DEVICE:
nothing here has run on a Quest.

## What landed

The chat data plane: simulator chat arrives, is logged, and
the wearer can send — but the composer UI is the next step,
not this one (see below).

- **The pure model** — `app/linkpoint/quest/xr/VrChat.kt`:
  `VrChatLog` (the lines in arrival order + an unread count),
  `ChatLine` (sender + text + kind + own), `ChatKind` (SAY /
  WHISPER / SHOUT / EMOTE / SYSTEM), and `ChatSend` (the
  parsed send: text + kind + the wire chatType + channel).
- **Receive** — `RegionConnect` takes an `onChat` listener
  (the same shape as `onRegionChanged`) and calls it with
  each decoded `Incoming.ChatFromSimulator` from the circuit's
  message flow. No listener means the line is dropped — the
  connect itself is unaffected, and the connect never answers
  chat on its own. The activity wires it to `chatLog`
  (appended on the region scope, re-rendered on the UI thread)
  and resets the log on each fresh login.
- **Send** — `RegionConnect.sendChat(text, chatType, channel
  = 0)` sends a reliable `Messages.chatFromViewer` on the
  circuit. It returns false — and sends nothing — when not
  CONNECTED or with no circuit: chat before the movement
  completes, or after a disconnect, has nowhere to go.
- **Status line** — the flat line names the latest chat line
  (`— chat: Pyn: hello`) while the log holds one, beside the
  presence count. The unread count is not shown: nothing has
  read the log yet, and a count with no panel to open would
  only nag.

## The wire (vendored trunk — nothing re-derived)

`Messages.parse` already decoded `ChatFromSimulator`
(fromName, sourceId, ownerId, sourceType, chatType, audible,
position, message) and `Messages.chatFromViewer` already built
the send (chatType 0 whisper, 1 normal, 2 shout; channel 0 is
public chat). This step adds no wire code — only the
shell-side shape around it.

## Honesty rules (all harness-checked)

- A blank message appends no line. A blank sender reads as
  "Resident" — the nameplate fallback (docs/M5-SOCIAL.md) —
  never a UUID fragment, never a name the grid did not give us.
- An unknown chatType still shows as SAY, never dropped: the
  grid may grow types we do not know yet.
- A "/me " prefix on an incoming line renders as EMOTE ("Pyn
  waves"); an outgoing emote keeps its "/me " prefix on the
  wire so other viewers render it.
- Our own send is logged at once (`appendOwn`), and the
  simulator's echo of it is dropped when it matches the last
  own line (same sender + text + kind) — one line per send,
  never a doubled echo. Someone else saying the same words
  still shows.
- The log caps at 50 lines, oldest dropped.
- Send parsing interprets only /shout, /whisper and /me. A
  known command with no text after it sends nothing; blank
  text sends nothing; anything else — plain text, or an unknown
  "/command ..." — goes out verbatim as SAY. The trunk's
  composer slash commands (/tp, /home, /follow — trunk
  c1c850b5) are viewer commands, not chat, and are NOT
  interpreted here: "/tp home" typed in VR goes out as the
  chat text "/tp home", which is what the wearer typed.

## Step 2 — the chat panel view + composer

Landed Dec 5, 2026 (remote 5888a5a3). The panel is
re-summonable after login, which is what step 1 owed.

- **The pure model** — `app/linkpoint/quest/xr/VrChatPanel.kt`:
  `ChatPanelLayout` (log area y 48..300, composer box + SEND row
  y 320..372, DONE y 392..436, status y 478 at 1024×512),
  `ChatPanelItem` (LOG / COMPOSER / SEND / DONE), `ChatPanelState`,
  `VrChatLog.panelLines()` (the newest 9 lines,
  `CHAT_PANEL_VISIBLE_LINES = 9`), and `ChatPanelToggle` (the Y
  press edge). The rasterizer shares the panel palette + 5×7 font
  with the login form; an empty log draws "NO CHAT YET"; SEND is
  dimmed while the draft is blank, teal otherwise; the composer
  shows the draft windowed to the cursor + caret, or "TAP TO
  TYPE" when empty.
- **The binding** — Y (left secondary,
  `TOUCH_BUTTON_SECONDARY`) toggles the panel after login; a held
  Y never re-fires. The Menu button is NOT bound: on Quest it
  opens Horizon OS's universal menu, left to the OS. X stays
  unbound. `CaptureSampler` owns the toggle state and steps it on
  every good sample (not panel-gated — the toggle is how a hidden
  panel comes back); `FrameLoop` delivers each new press once to
  `onChatToggle`, with the same delivered/failed counters as panel
  clicks.
- **The composer** — tapping it opens the existing VR keyboard
  with the chat draft as its field (`LoginFormField.CHAT`, label
  "CHAT", zero rect — never a form hit; `fieldAt` iterates
  `formFields`, which excludes CHAT). DONE on the keyboard
  returns to the chat view; SEND parses via `ChatSend.parse` and
  sends through `RegionConnect.sendChat` (the circuit `send` is
  atomic-sequence + channel, so the loop-thread call is safe);
  DONE closes the view and hides the panel. The draft stands
  across close; it clears on login success / Exit VR with the
  log.
- **Read state** — opening the panel marks the log read; lines
  arriving while it is open are marked read at once (in the
  `onChat` listener). The flat status line now shows the unread
  count (`— chat: Pyn: hello (2 unread)`) — step 1 deliberately
  hid it because no panel existed to open.

## NOT in this step

The IM thread view + reply composer — the wearer cannot pick
a thread or type a reply in VR yet; that is step 4, on the same
panel the chat view rides (landed Dec 5, 2026 — see below).
Group sessions, inventory offers, friendship offers and typing
notices are not 1:1 chat and are never logged as such — each
gets its own model when its step comes. First run on a Quest is
still owed.

## Also in this chunk

The `.gitignore` nit owed since the Gradle build landing
(STATE.md): `app/.cxx/` — the Gradle native build cache,
regenerated by every build — is now ignored, so the seed
tree is clean after a build.

## Step 3 — instant messages: receive + log + send

Landed Dec 5, 2026 (remote 6cd2877e). The IM data plane:
a 1:1 message arrives, is logged in its correspondent's thread,
and the wearer can send one back — but the thread view + reply
composer is the next step, not this one (see above).

- **The pure model** — `app/linkpoint/quest/xr/VrInstantMessage.kt`:
  `VrImLog` (one `ImThread` per correspondent, keyed by agent
  id, plus which thread spoke last), `ImThread` (peer + lines
  + unread count), `ImLine` (sender name + text + own), and
  `ImSend` (the parsed send: peer + text). A thread caps at 50
  lines, oldest dropped.
- **Receive** — `RegionConnect` takes an `onInstantMessage`
  listener (the same shape as `onChat`) and calls it with each
  decoded `Incoming.InstantMessage` from the circuit's message
  flow. No listener means the message is dropped — the connect
  itself is unaffected, and the connect never answers an IM on
  its own. The activity wires it to `imLog` (appended on the
  region scope, re-rendered on the UI thread) and resets the log
  on each fresh login. The connect delivers every dialog; the
  log is the filter — only dialog 0 (`MESSAGE_FROM_AGENT`) is
  a 1:1 chat line.
- **Send** — `RegionConnect.sendInstantMessage(toId, text,
  fromName)` sends a reliable `Messages.instantMessage` on the
  circuit (dialog 0, the deterministic XOR session id for the
  two agents, our avatar name as the fromName). It returns
  false — and sends nothing — when not CONNECTED or with no
  circuit: an IM before the movement completes, or after a
  disconnect, has nowhere to go.
- **Status line** — the flat line names the latest IM (`— IM:
  Pyn: hello`) while any thread holds a line, beside the public
  chat line, plus the total unread count across threads. Opening
  the chat panel does not clear it: an IM is not public chat.

## The IM wire (vendored trunk — nothing re-derived)

`Messages.parse` already decoded `ImprovedInstantMessage`
(fromGroup, fromAgentId, toAgentId, regionId, position,
offline, dialog, sessionId, timestamp, fromName, message,
binaryBucket) and `Messages.instantMessage` already built the
send (dialog 0, session id `imSessionId(agent, peer)` — the XOR
of the two agent ids, so both sides share one session — the
EstateBlock trailing u32 the decoder ignores). This step adds
no wire code — only the shell-side shape around it.

## Honesty rules (all harness-checked)

- Only dialog 0 is a 1:1 message. A group session (17), an
  inventory offer (4), a friendship offer (38), a typing
  notice (41/42) — none of them is logged: logging one as
  chat would invent a conversation that does not exist.
- A blank message appends no line. A blank sender reads as
  "Resident" — the chat-log / nameplate fallback — never a UUID
  fragment, never a name the grid did not give us. A thread
  whose peer name is still that fallback upgrades to the real
  name when a later message carries one.
- Our own send is logged at once (`appendOwn`), and an
  incoming line that duplicates our last own line in the same
  thread is dropped — the simulator does not normally echo our
  IMs back (unlike public chat), so the dedup is defensive, for
  a relay that does.
- A message we sent from another viewer logged in as us lands
  in the recipient's thread as an own line — the peer is the
  toAgentId, not us — and never opens a thread with ourselves.
  The offline flag changes nothing about the logging: an IM
  delivered on login after we were offline is still a message
  from that resident, in that thread.
- IMs carry no slash commands: "/shout hello" typed to a peer
  goes out verbatim as the text "/shout hello", which is what
  the wearer typed (unlike public chat, where the composer
  interprets /shout, /whisper and /me).

## Step 4 — the IM thread view + reply composer

Landed Dec 5, 2026 (remote 7a8f6c1f). The wearer can
pick a thread and type a reply in VR now — the IM data plane
step 3 built gets its view, on the same panel the chat view
rides.

- **The pure model** — `app/linkpoint/quest/xr/VrImPanel.kt`:
  `ImPanelMode` (LIST / THREAD), `ImPanelState`,
  `ImPanelLayout` (the thread rows + BACK on the same 1024×512
  panel), `ImPanelHit` (ThreadRow / Back),
  `VrImLog.listedThreads()` (the latest thread first, then the
  rest newest-created first), `ImThread.panelLines()` (the
  newest 9 lines), and `renderImPanelPixels` (the list view;
  the thread view reuses the chat view's rasterizer with the
  peer's name as the title and BACK for DONE, and no IMS
  button — the thread view is already inside the IMs).
- **The binding** — the chat view's IMS button (top-right,
  `ChatPanelItem.IMS`, its label badged "IMS (n)" while any
  thread is unread, capped at 99+) opens the thread list; a row
  opens that thread (and marks it read — the wearer is looking
  at it); BACK returns to the chat view from the list, or to the
  list from a thread. The thread's composer opens the VR
  keyboard on the IM draft (`LoginFormField.IM`, zero rect,
  never a form hit — the same discipline as CHAT); SEND parses
  via `ImSend.parse` and sends through
  `RegionConnect.sendInstantMessage`; DONE on the keyboard
  returns to the thread view. The draft stands across close; it
  clears on login success / Exit VR with the log.
- **Read state** — opening a thread marks it read, and lines
  arriving while it is open are marked read at once (in the
  `onInstantMessage` listener). Opening the list marks nothing
  read: the wearer has not read any thread yet. The flat status
  line keeps naming the latest IM + the total unread count; the
  count clears thread by thread as the wearer opens them. The
  chat view's IMS badge is the same count, so the wearer sees
  it before opening the panel.

## Honesty rules (all harness-checked)

- A thread row shows the peer's name, the unread count while
  any, and the latest line as its preview — never a name the
  grid did not give us (the "Resident" fallback, upgraded when
  named, rides the log from step 3).
- Unread rows draw bright, read rows dim — the eye finds the
  unread first, and a read row never shouts.
- The list shows at most 9 threads, the thread view at most 9
  lines — the newest, oldest first.
- A tap on an empty row opens nothing; a tap on BACK always
  goes back; a blank draft sends nothing ("NOTHING TO SEND");
  a send with nowhere to go says "NOT CONNECTED".
- A peer whose thread vanished (the log cleared under it)
  falls back to the list, never a dead view.
- The IMS button never overlaps the chat view's other rects,
  and the thread view never draws it: a hit on its rect there
  is a tap on an empty title row, never a navigation.

## NOT in this step (after step 4)

Inventory offers, friendship offers and typing notices are
still not 1:1 chat and are never logged as such — each gets
its own model when its step comes. Group sessions have their
own model now — step 5, below. First run on a Quest is still
owed.

## Step 5 — group sessions: receive + log + send

Landed Dec 5, 2026 (remote 83a04952). The group data
plane: simulator group lines arrive, are logged per session,
and the wearer can send — but the composer UI is the next
step, not this one (see below).

- **The pure model** — `app/linkpoint/quest/xr/VrGroupSession.kt`:
  `VrGroupLog` (one session per group conversation, keyed by
  the wire session id, plus which session spoke last),
  `GroupSession` (the session id, the group id from the
  toAgentId, the group's name — blank until the grid gives it
  — the lines, the unread count), `GroupLine` (speaker + text
  + own), and `GroupSend` (the parsed send: session + group +
  text). Each session caps at 50 lines, oldest dropped; our
  own send is logged at once, a relay echo of it dropped; a
  message sent from another viewer logged in as us lands in
  the session as an own line.
- **Receive** — `RegionConnect` takes an `onGroupMessage`
  listener (the same shape as `onInstantMessage`) and calls
  it with each decoded `Incoming.InstantMessage` whose dialog
  is `SESSION_SEND` (17). The connect delivers every
  ImprovedInstantMessage to `onInstantMessage` as well — a
  group line reaches both listeners, and each log decides
  what counts (the 1:1 log ignores dialog 17, the group log
  ignores everything else). No listener means the line is
  dropped — the connect itself is unaffected, and the connect
  never answers a group message on its own. The activity
  wires it to `groupLog` (appended on the region scope,
  re-rendered on the UI thread) and resets the log on each
  fresh login.
- **Send** — `RegionConnect.sendGroupMessage(sessionId,
  groupId, text, fromName)` sends a reliable
  `Messages.instantMessage` with dialog 17, the group session
  id as the IM session id and the group id as the toAgentId —
  the two carried separately, never assumed equal. It returns
  false — and sends nothing — when not CONNECTED or with no
  circuit: a group send before the movement completes, or
  after a disconnect, has nowhere to go.
- **Status line** — the flat line names the latest group line
  (`— Group chat: Pyn: hello`, or `— Group <name>: Pyn:
  hello` once the grid has named the session) while the log
  holds one, beside the IM line. The unread count is shown:
  no group view exists yet to read the lines, so the count
  stands until step 6's panel clears it session by session —
  the status line is the only reader until then, and it does
  not clear the count.

## The group wire (vendored trunk — nothing re-derived)

`Messages.parse` already decoded `ImprovedInstantMessage`
(fromAgentId, toAgentId, dialog, sessionId, fromName,
message) and `Messages.instantMessage` already built the
send (dialog 0 by default, the session id carried as
`sessionIdForIm`). This step adds no wire code — only the
shell-side shape around it: dialog 17 is a message in a
group session, keyed by the wire session id, addressed to
the group. The trunk's `GroupChatEntry` model (one line in a
group session, kept separate from 1:1 resident IMs) is the
same split this log makes.

## Honesty rules (all harness-checked)

- A blank message appends no line. A blank speaker reads as
  "Resident" — the nameplate fallback (docs/M5-SOCIAL.md) —
  never a UUID fragment, never a name the grid did not give us.
- A session is keyed by the wire session id, never by the
  group id alone: two sessions addressed to the same group
  stay two sessions while their session ids differ.
- The session's name is blank until the grid gives it to us
  (the wearer's group list, from AgentGroupDataUpdate — the
  resolution step is owed, not invented here); the display
  label meanwhile is "Group chat", a label, not a name claim.
- A 1:1 message, a group notice, an offer, a typing notice,
  a session start or a session leave is never a group chat
  line: each is its own thing, with its own step.
- Our own send is logged at once (`appendOwn`), and the
  simulator's echo of it is dropped when it matches the last
  own line in the session.

## NOT in this step (after step 5)

The group view + reply composer (the wearer cannot pick a
session or type a reply in VR yet — that is step 6, on the
same panel the chat and IM views ride — landed Dec 5, 2026,
see below). The group-name resolution (from
AgentGroupDataUpdate) is owed with it: the `named()` seam is
in the model, the connect does not surface the group list yet.
Inventory offers, friendship offers and typing notices are
still not group chat and are never logged as such — each gets
its own model when its step comes. First run on a Quest is
still owed.

## Step 6 — the group view + reply composer + the group-name resolution

Landed Dec 5, 2026 (remote 8f984491). The wearer can pick a
session and type a reply in VR now — the group data plane
step 5 built gets its view, on the same panel the chat and IM
views ride — and the sessions take their real names from the
wearer's group list, so "Group chat" is only the label while
the grid has not named the session yet.

- **The pure model** — `app/linkpoint/quest/xr/VrGroupPanel.kt`:
  `GroupPanelMode` (LIST / SESSION), `GroupPanelState`,
  `GroupPanelLayout` (the session rows + BACK on the IM list's
  layout — the same 1024×512 panel, the same nine rows at 28
  px pitch, the same BACK rect, so the two lists can never
  drift), `GroupPanelHit` (SessionRow / Back),
  `VrGroupLog.listedSessions()` (the latest session first,
  then the rest newest-created first), `GroupSession
  .panelLines()` (the newest 9 lines), and
  `renderGroupPanelPixels` (the list view; the session view
  reuses the chat view's rasterizer with the group's display
  name as the title and BACK for DONE, and no IMS / GROUPS
  button — the session view is already inside the groups).
- **The binding** — the chat view's GROUPS button (top-left,
  `ChatPanelItem.GROUPS`, its label badged "GROUPS (n)" while
  any session is unread, capped at 99+) opens the session
  list; a row opens that session (and marks it read — the
  wearer is looking at it); BACK returns to the chat view from
  the list, or to the list from a session. The session's
  composer opens the VR keyboard on the group draft
  (`LoginFormField.GROUP`, zero rect, never a form hit — the
  same discipline as CHAT and IM); SEND parses via
  `GroupSend.parse` and sends through
  `RegionConnect.sendGroupMessage`; DONE on the keyboard
  returns to the session view. The draft stands across close;
  it clears on login success / Exit VR with the log.
- **Read state** — opening a session marks it read, and lines
  arriving while it is open are marked read at once (in the
  `onGroupMessage` listener). Opening the list marks nothing
  read: the wearer has not read any session yet. The flat
  status line keeps naming the latest group line + the total
  unread count; the count clears session by session as the
  wearer opens them. The chat view's GROUPS badge is the same
  count, so the wearer sees it before opening the panel.
- **The group-name resolution** — `RegionConnect` takes an
  `onAgentGroupData` listener (the same shape as
  `onGroupMessage`) and calls it with each decoded
  `Incoming.AgentGroupData` from the circuit's message flow.
  The activity wires it to `groupLog` (`applyGroupData`:
  each `GroupInfo` names the sessions of its group, by group
  id — a later entry for the same group wins, a group with no
  session names nothing, a blank name names nothing, and the
  lines and unread counts are untouched) and re-renders the
  status line, so a named session reads "Group \<name>:" there
  too. The update is applied only when its agent id is ours —
  a list about anyone else is not ours to apply. The trunk's
  `Messages.parse` already decoded AgentGroupDataUpdate
  (agent id, group id, powers, accept-notices, insignia,
  contribution, name — a NULL_UUID group is skipped by the
  decode); this step adds no wire code — only the shell-side
  shape around it.

## Honesty rules (all harness-checked)

- A session row shows the group's display name — its real
  name once the grid has given it, "Group chat" only while
  unnamed — the unread count while any, and the latest line
  as its preview — never a name the grid did not give us (the
  `named()` seam from step 5, upgraded here by the group list).
- Unread rows draw bright, read rows dim — the eye finds the
  unread first, and a read row never shouts.
- The list shows at most 9 sessions, the session view at most
  9 lines — the newest, oldest first.
- A tap on an empty row opens nothing; a tap on BACK always
  goes back; a blank draft sends nothing ("NOTHING TO SEND");
  a send with nowhere to go says "NOT CONNECTED".
- A session whose log cleared under it falls back to the list,
  never a dead view.
- The GROUPS button never overlaps the chat view's other rects,
  and the session view never draws it (nor the IMS button): a
  hit on either rect there is a tap on an empty title row,
  never a navigation.
- Naming is a label change, never a read: applying the group
  list moves no unread count and drops no line.

## NOT in this step (after step 6)

Inventory offers, friendship offers and typing notices are
still not group chat and are never logged as such — each gets
its own model when its step comes. The face-driven social cues
for others over Layer 2 are still blocked on the base surface
(linkpoint-base remote main unchanged at `f251ca87`, no
gaze→LookAt surface yet). First run on a Quest is still owed.

## Step 7 — typing notices as presence in the IM thread view

Landed Dec 5, 2026 (remote cffca0d9). A typing notice is
presence, not text: the wearer sees that a correspondent is
typing, in the thread where the message will land — the list
row reads "Pyn (2): hello (typing)" while they type, and the
open thread shows "Pyn is typing..." on its status line. Our
own typing is never announced: no send path exists for it, and
the model ignores our own notices outright.

- **The pure model** — `app/linkpoint/quest/xr/VrTyping.kt`:
  `VrTyping` (one `TypingEntry` per typing peer: the peer id,
  their name, the wall-clock ms of the last start notice) with
  a 15 s expiry (`TYPING_TIMEOUT_MS`): a start records or
  refreshes the peer, a stop clears them at once, and a start
  with no stop expires on its own — the peer's viewer may have
  crashed or the stop may be lost, and presence must not stick
  forever. The expiry is judged against the time the caller
  passes in, so the model stays pure and the harness pins the
  boundary exactly.
- **The binding** — `RegionConnect` takes an `onTyping`
  listener (the same shape as `onGroupMessage`) and calls it
  with each decoded `Incoming.InstantMessage` whose dialog is
  `TYPING_START` (41) or `TYPING_STOP` (42). The connect
  delivers every ImprovedInstantMessage to `onInstantMessage`
  as well — a typing notice reaches both listeners, and each
  model decides what counts (the 1:1 log ignores dialogs
  41/42, the typing presence ignores everything else). The
  activity wires it to `typing` (appended on the region scope,
  a volatile swap like the logs) and resets the presence on
  each fresh login. A real 1:1 message from the peer clears
  their typing in the `onInstantMessage` listener — they sent
  the text, so the presence ends even when the simulator's
  stop notice never arrives.
- **The view** — the pixels provider prunes the presence with
  the frame time into a local copy (the volatile is never
  written by the loop thread, so no race with the region
  scope's next note) and hands it to the panel state:
  `ImPanelState.typingPeers` (the typing peers, by id) marks
  the list rows, and `ImPanelState.typingLine` ("Pyn is
  typing...") rides the thread view into the chat rasterizer's
  new `ChatPanelState.typingLine`, drawn teal on the status
  line — only when no status is showing, because a send
  confirmation or refusal matters more than presence and the
  two never share the line. The flat status line does not name
  it: a typing notice is not a message, and the flat line
  names messages.

## Honesty rules (all harness-checked)

- Only dialogs 41 / 42 count. A group line, an offer, a 1:1
  message — none of them is a typing notice, and none of them
  moves the presence (except through `clearFor`, below).
- A notice from ourselves is ignored: our own typing is never
  shown as someone else's.
- A blank sender reads as "Resident" — the chat-log /
  nameplate fallback — never a UUID fragment, never a name the
  grid did not give us. A later start carrying a real name
  upgrades a "Resident" entry; a blank name never overwrites
  a real one.
- A repeat start refreshes the entry: a peer still typing
  re-sends the notice, and each one extends the presence. A
  stop clears it at once; a start with no stop expires after
  exactly 15 s (live at the boundary, gone 1 ms past it).
- Pruning drops only the expired entries and returns the same
  value when nothing expired, so the panel's pixel cache still
  hits while nothing changes.
- A message from the peer clears their typing (`clearFor`) —
  the presence ends with the text it was waiting for.

## NOT in this step (after step 7)

Inventory offers have their own model now — step 8, below.
Friendship offers are still not chat and are never logged as
such — each gets its own model when its step comes. Announcing
our own typing has no send path and is not in this step; typing
in group sessions is not a grid thing — the notices are 1:1.
The face-driven social cues for others over Layer 2 are still
blocked on the base surface (linkpoint-base remote main
unchanged at `f251ca87`, no gaze→LookAt surface yet). First run
on a Quest is still owed.

## Step 8 — inventory offers: receive + log + accept/decline

Landed Dec 5, 2026 (remote 06cd9943). An inventory offer is
something another resident — or a scripted object — wants to
give us, which needs an explicit answer. It is not chat and
never lands in any chat log: the step-3 log ignores dialogs
4/9, the group log ignores them, the typing presence ignores
them, and this log ignores every other dialog. The offer data
plane: simulator offers arrive, are logged per session, and
the wearer can answer — but the offer view + ACCEPT / DECLINE
buttons are the next step, not this one (see below).

- **The pure model** — `app/linkpoint/quest/xr/VrInventoryOffer.kt`:
  `VrOfferLog` (one `InventoryOfferEntry` per offer, keyed by
  the wire session id, plus which offer arrived last),
  `InventoryOfferEntry` (the session id, the offerer — a
  resident's agent id, or the object's id for a task offer —
  the sender name, the item name as the grid sent it, the
  asset type + item id parsed from the binary bucket, the
  task-offer flag, the raw bucket, and the answer state
  PENDING / ACCEPTED / DECLINED), and `OfferSend` (the
  answer command: the offer + accept). Each entry caps the
  log at 20 offers, oldest dropped.
- **Receive** — `RegionConnect` takes an `onInventoryOffer`
  listener (the same shape as `onTyping`) and calls it with
  each decoded `Incoming.InstantMessage` whose dialog is
  `INVENTORY_OFFERED` (4) or `TASK_INVENTORY_OFFERED` (9).
  The connect delivers every ImprovedInstantMessage to
  `onInstantMessage` as well — an offer reaches both
  listeners, and each log decides what counts (the 1:1 log
  ignores dialogs 4/9, the offer log ignores everything
  else). No listener means the offer is dropped — the connect
  itself is unaffected, and the connect never answers an offer
  on its own. The activity wires it to `offerLog` (appended on
  the region scope, re-rendered on the UI thread) and resets
  the log on each fresh login.
- **Answer** — `RegionConnect.answerInventoryOffer(offer,
  accept, fromName)` sends a reliable `Messages.instantMessage`
  to the offerer on the offer's session id, carrying the
  offer's own binary bucket back, byte for byte — dialog 5 /
  6 for a resident offer, 10 / 11 for a task offer — with an
  empty message text: the dialog and the bucket are the
  answer. It returns false — and sends nothing — when not
  CONNECTED or with no circuit: an answer before the movement
  completes, or after a disconnect, has nowhere to go. The
  activity marks the entry answered only after the send
  succeeds, so a failed send never reads as answered.
- **Status line** — the flat line names the latest offer
  (`— Offer: Pyn: a gift`) while the log holds one, beside the
  group line, plus the unanswered count. The count stands
  until step 9's panel clears it offer by offer — the status
  line is the only reader until then, and it does not clear
  the count.

## The offer wire (vendored trunk — nothing re-derived)

`Messages.parse` already decoded `ImprovedInstantMessage`
(fromAgentId, toAgentId, dialog, sessionId, fromName,
message, binaryBucket), `Messages.parseInventoryOfferBucket`
already read the offer bucket (`[S8 assetType][UUID itemId?]`
— the trunk's `PendingOffer.InventoryOffer` carries the same
fields), and `Messages.instantMessage` already built the
send (dialog + session id + binary bucket carried as given).
This step adds no wire code — only the shell-side shape
around it: dialog 4 is an offer from a resident, dialog 9
from a scripted object, keyed by the wire session id, and
the answer is dialog 5 / 6 (resident) or 10 / 11 (task) on
that same session id, to the offerer, with the offer's bucket
echoed back — the standard viewer's accept/decline shape.

## Honesty rules (all harness-checked)

- Only dialogs 4 / 9 count. A 1:1 message, a group line, a
  typing notice, a friendship offer — none of them is an
  inventory offer, and none of them moves this log.
- An offer from ourselves is ignored: we do not answer our
  own offers, and one arriving back (a relay echo) is not a
  pending gift.
- A blank sender reads as "Resident" — the chat-log /
  nameplate fallback — never a UUID fragment, never a name
  the grid did not give us. A re-offer carrying a real name
  upgrades a "Resident" entry; a blank name never overwrites
  a real one.
- The item's name is the message text the grid sent; when it
  is blank the entry still stands — the offer is real, the
  name is only missing — and the display falls back to the
  asset-type label ("Texture", "Object", "Item", ... from the
  trunk's `PendingOffer.assetTypeLabelFor`), never an invented
  name.
- An offer is keyed by its wire session id, never by the item
  id alone: two offers of different items in one session are
  one offer, and the session is what the simulator matches
  the answer to.
- A re-offer of an unanswered session replaces the entry
  (same offer, possibly updated text); a re-offer of an
  answered session is ignored — the answer stands, and
  answering twice would give the item twice.
- The answer echoes the offer's own binary bucket back, byte
  for byte — the simulator matches the answer to the offer by
  session id + bucket, so the shell never re-encodes what the
  grid sent (a bucketless offer is answered bucketless, not
  with a fabricated type byte).
- An entry's answer moves once: PENDING → ACCEPTED or
  DECLINED, and a second answer is a no-op in the model — the
  connect's send is the only place an answer goes out.

## NOT in this step (after step 8)

The offer view + ACCEPT / DECLINE buttons (the wearer cannot
answer in VR yet — that is step 9, on the same panel the chat,
IM and group views ride). Friendship offers are still not chat
and are never logged as such — each gets its own model when
its step comes. The face-driven social cues for others over
Layer 2 are still blocked on the base surface (linkpoint-base
remote main unchanged at `f251ca87`, no gaze→LookAt surface
yet). First run on a Quest is still owed.

## Step 9 — the offer view + ACCEPT / DECLINE buttons

Landed Dec 5, 2026 (remote 7e13dbd0). The offer log step 8 built
becomes something the wearer can read and answer while
in-world: the chat view gains an OFFERS button that opens the
offer list, and a row opens that offer — its sender, item,
type and answer state — with ACCEPT and DECLINE side by side
and BACK under them. The answer rides the region connect's
`answerInventoryOffer` path step 8 built; this step adds no
wire code — only the shell-side view around it.

- **The pure panel** — `app/linkpoint/quest/xr/VrOfferPanel.kt`:
  `OfferPanelMode` (LIST / OFFER), `OfferPanelState` (the
  visible slice of the log, or the open offer, plus hover and
  the status line), `VrOfferLog.listedOffers` (the latest
  offer first, then the rest newest-created first — the same
  order the thread and session lists use), `OfferPanelLayout`
  (the list's hit test, shared with the IM thread list's
  layout — the same nine rows at 28 px pitch, the same BACK
  rect), and `OfferDetailLayout` (the detail's hit test:
  ACCEPT / DECLINE on the composer row, BACK on the form's
  button rect). The list rows read "Pyn: a gift", with
  " (ACCEPTED)" / " (DECLINED)" while answered — unanswered
  rows bright, answered rows dim, so the eye finds the
  unanswered first. The detail shows FROM, ITEM (the grid's
  own text, or the asset-type label when the grid sent none),
  TYPE (the asset-type label, with " — TASK" for an object
  offer), and STATUS (PENDING / ACCEPTED / DECLINED).
- **The chat view's OFFERS button** — `VrChatPanel.kt`:
  `ChatPanelItem.OFFERS` + `ChatPanelLayout.offerButton` (top
  row, right of GROUPS, clear of the centred title) + the
  `offerUnanswered` badge on `ChatPanelState`, drawn with the
  IMS / GROUPS buttons and hidden with them in the thread /
  session views. The badge is the same unanswered count the
  flat status line names, so the wearer sees it before
  opening the panel.
- **The activity** — `QuestVrActivity.kt`: `offerOpen` /
  `offerSessionId` + the offer pixels provider (the offer is
  read from the live log each frame, so an answer landing
  while the view is open dims its buttons the same frame; a
  log cleared under an open offer falls back to the list) +
  the click dispatch (a row opens that offer, BACK returns to
  the chat view from the list or to the list from an offer) +
  `answerOffer` (the offer + accept through
  `RegionConnect.answerInventoryOffer`, the entry marked only
  after the send succeeds, "ACCEPTED" / "DECLINED" on the
  view's status line, "NOT CONNECTED" when the send has
  nowhere to go). The offer view closes with the chat panel
  (`closeChatPanel`) and clears on a fresh login, like the IM
  and group views; an unanswered offer stays unanswered
  across a close.
- **Status line** — the flat line keeps naming the latest
  offer + the unanswered count; the count clears offer by
  offer as the wearer answers them, and the status line
  itself never clears it.

## Honesty rules (all harness-checked)

- Opening an offer marks nothing — only ACCEPT / DECLINE
  answers it, and the unanswered count clears offer by offer
  as the answers land. The list is not a reader.
- An answered offer still opens — the wearer can see what
  they answered — but its buttons draw dimmed and are inert:
  a tap on them sends nothing, so answering twice can never
  give the item twice. The model refuses a second answer
  too (`VrOfferLog.markAnswered` is a no-op on an answered
  session).
- A failed send never reads as answered: the entry is marked
  only after `answerInventoryOffer` returns true, and the
  view says "NOT CONNECTED" instead.
- The OFFERS badge and the flat status line name the same
  count — the log's `totalUnanswered` — so the panel and the
  line can never disagree.

## NOT in this step (after step 9)

The face-driven social cues for others over Layer 2 are still
blocked on the base surface (linkpoint-base remote main
unchanged at `f251ca87`, no gaze→LookAt surface yet). First
run on a Quest is still owed.

## Step 10 — friendship offers: receive + log + accept/decline

Landed Dec 5, 2026 (remote ca8da193). A friendship offer is its
own model, the way an inventory offer got its own in step 8:
another resident asking to be on our friends list, which
needs an explicit answer — never chat, never a 1:1 IM, never
a group line.

- **The pure model** — `app/linkpoint/quest/xr/VrFriendshipOffer.kt`:
  `VrFriendLog` + `FriendshipOfferEntry` + `FriendAnswerState`
  + `FriendSend`: one entry per offer, keyed by the wire
  session id (the transaction id the answer rides back on),
  capped at 20 entries, a blank sender reading "Resident"
  with upgrade on a re-offer, a re-offer of an unanswered
  session replacing the entry and a re-offer of an answered
  session ignored, an answer moving once (PENDING → ACCEPTED
  or DECLINED). The offer's text is the message the grid
  sent; when it is blank the entry still stands and the
  display falls back to the sender's name alone.
- **The answer is not an IM** — dialogs 39 / 40
  (`FRIENDSHIP_ACCEPTED` / `FRIENDSHIP_DECLINED`) are what
  the grid sends the *offerer* when an offer they sent is
  answered (the flat viewer's `ViewerSession.onInstantMessage`
  reads them that way — 39 adds the accepter to our friends
  list, 40 is only a notice). The wearer's answer rides the
  low-priority AcceptFriendship (297) / DeclineFriendship
  (298) messages instead — the same two calls the flat
  viewer's `acceptOffer` / `declineOffer` send — with the
  offer's session id as the transaction id. Accepting also
  carries the calling-card folder: the flat viewer files the
  card in the inventory folder whose `typeDefault == 2`,
  falling back to the inventory root, then to the zero UUID.
  The shell reads that folder from the inventory skeleton
  (M6 step 12, docs/M6-INVENTORY.md —
  `VrInventory.callingCardFolderId`, built from the login
  reply) and the activity supplies it on every accept — the
  parameter default stays the zero UUID for a caller with no
  inventory, and the send is well-formed either way.
- **The region connect** — `RegionConnect.kt`:
  `onFriendshipOffer` (dialog 38 goes to the friend listener
  too — the 1:1 log ignores it, the friend log ignores
  everything else) + `answerFriendshipOffer` (the offer +
  accept + calling-card folder through `FriendSend`,
  false — and nothing sent — when not CONNECTED or with no
  circuit).
- **The activity** — `QuestVrActivity.kt`: `friendLog`
  (volatile, like the other logs) + `friendLine()` on the
  flat status line (" — Friend request: Pyn (1 unanswered)"),
  clearing on a fresh login like the other logs.

## Honesty rules (all harness-checked)

- Only dialog 38 counts. A 1:1 message, a group line, a
  typing notice, an inventory offer, and the answer dialogs
  39 / 40 — none of them is a friendship offer, and none of
  them moves this log. Dialog 38 does not land in the offer
  log either, and the offer log's own dialogs do not land in
  the friend log.
- An offer from ourselves is ignored: we do not befriend
  ourselves, and a relay echo is not a pending request.
- A re-offer of an answered session is ignored — the answer
  stands, and answering twice would befriend twice. The
  model refuses a second answer too (`VrFriendLog
  .markAnswered` is a no-op on an answered session).
- A failed send never reads as answered: the entry is marked
  only after `answerFriendshipOffer` returns true.
- The calling-card folder is the real folder the grid sent
  (M6 step 12, docs/M6-INVENTORY.md) — the folder with
  `typeDefault == 2`, then the inventory root, then the zero
  UUID when login carried neither. The shell does not invent
  a folder id, and the doc says so instead of hiding it.
- Divergence noted, not copied: the flat viewer's
  `onInstantMessage` lumps dialogs 38 and 41 in one arm (a
  friendship offer and a typing-start notice share a
  `system()` line). This shell keeps them separate — 41/42
  belong to the typing presence step 7 built — so a typing
  notice never reads as a friendship offer here.

## NOT in this step (after step 10)

The friend view + ACCEPT / DECLINE buttons are the next step
(step 11), on the same panel the chat, IM, group and offer
views ride. The face-driven social cues for others over Layer
2 are still blocked on the base surface (linkpoint-base remote
main unchanged at `f251ca87`, no gaze→LookAt surface yet).
First run on a Quest is still owed.

## Step 11 — the friend view + ACCEPT / DECLINE buttons

Landed Dec 5, 2026 (remote b54dd900). The friend log step 10 built becomes
something the wearer can read and answer while in-world: the
chat view gains a FRIENDS button that opens the friend list,
and a row opens that request — its sender, message and answer
state — with ACCEPT and DECLINE side by side and BACK under
them. The answer rides the region connect's
`answerFriendshipOffer` path step 10 built; this step adds no
wire code — only the shell-side view around it.

- **The pure panel** — `app/linkpoint/quest/xr/VrFriendPanel.kt`:
  `FriendPanelMode` (LIST / FRIEND), `FriendPanelState` (the
  visible slice of the log, or the open request, plus hover and
  the status line), `VrFriendLog.listedFriends` (the latest
  request first, then the rest newest-created first — the same
  order the thread, session and offer lists use),
  `FriendPanelLayout` (the list's hit test, shared with the IM
  thread list's layout — the same nine rows at 28 px pitch, the
  same BACK rect), and `FriendDetailLayout` (the detail's hit
  test: ACCEPT / DECLINE on the composer row, BACK on the
  form's button rect — the offer detail's rects, so the two
  answer views can never drift). The list rows read "Pyn: be
  my friend", with " (ACCEPTED)" / " (DECLINED)" while
  answered — unanswered rows bright, answered rows dim, so the
  eye finds the unanswered first. The detail shows FROM,
  MESSAGE (the grid's own text, or "—" when the grid sent
  none), STATUS (PENDING / ACCEPTED / DECLINED), and RIGHTS
  (SEE ONLINE, the right accepting grants — step 105,
  docs/M6-FRIEND-OFFER-RIGHTS.md).
- **The chat view's FRIENDS button** — `VrChatPanel.kt`:
  `ChatPanelItem.FRIENDS` + `ChatPanelLayout.friendButton` (top
  row, right of the centred title and left of IMS, clear of
  both — the centred title ends at 0.5469 and IMS starts at
  0.8281) + the `friendUnanswered` badge on `ChatPanelState`,
  drawn with the IMS / GROUPS / OFFERS buttons and hidden with
  them in the thread / session views. The badge is the same
  unanswered count the flat status line names, so the wearer
  sees it before opening the panel.
- **The activity** — `QuestVrActivity.kt`: `friendOpen` /
  `friendSessionId` + the friend pixels provider (the request
  is read from the live log each frame, so an answer landing
  while the view is open dims its buttons the same frame; a
  log cleared under an open request falls back to the list) +
  the click dispatch (a row opens that request, BACK returns to
  the chat view from the list or to the list from a request) +
  `answerFriend` (the request + accept through
  `RegionConnect.answerFriendshipOffer`, the entry marked only
  after the send succeeds, "ACCEPTED" / "DECLINED" on the
  view's status line, "NOT CONNECTED" when the send has
  nowhere to go). The friend view closes with the chat panel
  (`closeChatPanel`) and clears on a fresh login, like the IM,
  group and offer views; an unanswered request stays
  unanswered across a close.
- **Status line** — the flat line keeps naming the latest
  request + the unanswered count; the count clears request by
  request as the wearer answers them, and the status line
  itself never clears it.

## Honesty rules (all harness-checked)

- Opening a request marks nothing — only ACCEPT / DECLINE
  answers it, and the unanswered count clears request by
  request as the answers land. The list is not a reader.
- An answered request still opens — the wearer can see what
  they answered — but its buttons draw dimmed and are inert:
  a tap on them sends nothing, so answering twice can never
  befriend twice. The model refuses a second answer too
  (`VrFriendLog.markAnswered` is a no-op on an answered
  session).
- A failed send never reads as answered: the entry is marked
  only after `answerFriendshipOffer` returns true, and the
  view says "NOT CONNECTED" instead.
- The FRIENDS badge and the flat status line name the same
  count — the log's `totalUnanswered` — so the panel and the
  line can never disagree.

## NOT in this step (after step 11)

The face-driven social cues for others over Layer 2 are still
blocked on the base surface (linkpoint-base remote main
unchanged at `f251ca87`, no gaze→LookAt surface yet). First
run on a Quest is still owed.
