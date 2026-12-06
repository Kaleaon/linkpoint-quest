# M6 parity — in-world chat, steps 1–2: receive + log + send + panel view + composer

Landed Dec 5, 2026. Step 1 host-verified by ProbeHarness
section 55 (20 checks, harness 942 total); step 2 by section 56
(15 checks, harness 957 total). Still UNVERIFIED-ON-DEVICE:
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

Instant messages (`Incoming.InstantMessage`, already decoded
by the vendored trunk) — local chat only; IMs are a later M6
step. First run on a Quest is still owed.

## Also in this chunk

The `.gitignore` nit owed since the Gradle build landing
(STATE.md): `app/.cxx/` — the Gradle native build cache,
regenerated by every build — is now ignored, so the seed
tree is clean after a build.
