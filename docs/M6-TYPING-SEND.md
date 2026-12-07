# M6, step 78 — send typing notices from VR

Landed Dec 7, 2026 — remote `82dc6ed8b716042f9fb7bd3df68bb3a885437d34` — UNVERIFIED-ON-DEVICE until a real Quest runs it.

## What it is

Step 7 built the inbound half of typing: the peer's
typing notices arrive as presence in the IM thread view
("Pyn (2): hello (typing)", "Pyn is typing..." on the
open thread's status line). The wearer's own typing was
never announced back — the grid sends typing notices to
us, we sent none. Now the VR keyboard opening on an IM
or group composer announces our typing to the peer (or
the session's members), and every keyboard close sends
the stop, so the peer's viewer shows us typing the way
ours shows them typing.

The episode is one value on the activity (`VrTypingSend`):
which conversation a start is currently out for, and
whether one is out at all. Opening the keyboard on the
IM composer starts a 1:1 episode for the open thread's
peer; opening it on the group composer starts a session
episode for the open session's ids. DONE on the keyboard
stops it, and so does closing the chat panel, exiting VR,
a fresh panel, or entering the world — every site the
keyboard closes is a stop site, so a closed composer can
never leave a live presence behind. A fresh login starts
with nothing started: a start out for the old account's
conversation is not a start for the new one, and the old
circuit is gone, so there is no stop to send — the peer's
15-second expiry ends the stale presence on their side.

## The wire

`ImprovedInstantMessage` with dialog 41 (StartTyping) /
42 (StopTyping) and the literal text "typing", ported
field-for-field from linkpoint-base — the trunk's
`Messages.instantMessage` builder already carries both
the dialog and the session-id parameters, so no SEAM
entry is owed. The base's `ViewerSession.sendTyping` /
`sendSessionTyping` (F247.1) is the shape: the official
viewer's `LLIMModel::sendTypingState` packs exactly that
string for both dialogs; the dialog byte is the whole
signal and the text is a fixed token, never shown. An
earlier version of the base sent empty text on a KDoc's
say-so that LibreMetaverse's send shape was the model —
LibreMetaverse has no typing send at all; the viewer
source is the authority, and this step follows it.

The 1:1 form carries our avatar name as the fromName,
the peer as the toId, and the deterministic session id
for the two agents (`Messages.imSessionId`) — the same
defaults `sendInstantMessage` uses. The session form
carries the group as the toId and the session id as
`sessionIdForIm` — the same shape `sendGroupMessage`
uses. (In the base the two coincide: `groupChatIm` uses
the session key for both, because a group chat session's
key IS the group id; the shell keeps them separate the
way its group send does.) Fire-and-forget: the grid
drops typing for offline recipients rather than storing
it (OpenSim's offline filter), so there is nothing to
confirm.

## The correction

Step 7's doc said typing in group sessions does not
exist ("the grid's typing notices are 1:1") — that was
wrong for the send side: the base carries
`sendSessionTyping` beside `sendTyping`, addressing the
session the way its other traffic is addressed, so a
group session gets the same start / stop. The step-7
doc's "NOT in this step" paragraph in `VrTyping.kt`
now points here instead of claiming no send path
exists. The receive side is unchanged: a group-session
typing notice still arrives as a 1:1 typing presence
keyed by the sender — the grid routes a session typing
notice to the session's members, and each member's
viewer shows the sender typing.

## The model

`VrTypingSend.kt` (new), the delete arm's shape (step
38) — one immutable value, the loop thread holding it
in one var, so one write swaps the whole episode:

- `TypingTarget` — `OneToOne(peerId)` or
  `Group(sessionId, groupId)`, the session id and the
  group id carried separately, the send's own rule.
- `TypingSendAction` — `None` / `Start(target)` /
  `Stop(target)` / `Restart(stopTarget, startTarget)`.
- `VrTypingSend` — the target (if any) and whether a
  start is out; `EMPTY` is nothing started, the
  fresh-login state. `begin(target)`: nothing started
  sends a start; already started on the same target
  sends nothing — the peer already sees us typing, and
  a repeat start would only refresh their timer;
  already started on another target restarts (stop the
  old, start the new) — a peer never keeps a presence
  for a conversation we left; a null target sends
  nothing — there is nobody to announce to. `end()`:
  a start out sends a stop to its target; nothing
  started sends nothing.
- `TYPING_NOTICE_TEXT` is "typing", the base's fixed
  token.

The activity adopts the new value only when the start
went out — a start that never reached the grid is not
an episode, so a later stop would be a stop for a start
the peer never saw. An end is adopted regardless: the
episode is over locally the moment the keyboard closes,
whether the grid heard the stop or not, and the peer's
15-second expiry (the receive model's
`TYPING_TIMEOUT_MS`) bounds a stale presence. A
restart's stop is best-effort for the same reason; the
new episode is adopted only when the new start went
out, else the episode ends.

## The send

`RegionConnect.sendTyping(toId, fromName, typing)` and
`RegionConnect.sendSessionTyping(sessionId, groupId,
fromName, typing)` — a reliable ImprovedInstantMessage
with dialog 41 / 42 and the "typing" text; false,
sending nothing, when not CONNECTED or with no circuit.
The caller owns the episode state (the activity's
`typingSend`), adopting the new value only when a start
returns true.

## The view

No new view and no layout change: the keyboard opening
is the announcement, and its closing is the end. The
composer opens the keyboard exactly as before (IM on
the thread view, GROUP on the session view); the only
visible difference is on the peer's screen. The chat
composer (local chat, channel 0) and the dialog textbox
never announce typing — typing notices are IM-only, the
base's rule — and neither does any other keyboard
field: `beginTyping` reads the field the keyboard opened
on and returns at once for anything but IM / GROUP.

## What it is not

- No typing while the keyboard is closed: DONE ends the
  episode even though the draft stands — the wearer
  stopped typing when they dismissed the keyboard, and
  the draft standing across close is the chat draft's own
  rule, not a typing state.
- No refresh timer: a long typing episode sends one
  start, never a repeat. The peer's 15-second expiry
  could clear the presence mid-episode if the wearer
  types for longer without closing — the same expiry the
  receive side applies to a peer whose stop never
  arrives — and a re-open re-announces. A periodic
  re-send is a named later chunk, not this step.
- No Layer 2: typing is the grid's own IM surface, sent,
  not streamed.
- No change to the receive side: step 7's presence,
  expiry, and "Resident" fallback are untouched.

## Verification

ProbeHarness section 132 (11 checks, harness 2018 total):
the token ("typing"); the model (begin from EMPTY
starts and records the target; begin on the same target
sends nothing and keeps the episode; begin on a
different target restarts with stop-then-start; begin
with no target sends nothing; end stops a started
episode and is a no-op otherwise); the 1:1 send
(reliable, dialog 41, the "typing" text, the
deterministic session id, read back field-for-field);
the 1:1 stop (dialog 42, same text and session id);
the session send (dialog 41 to the group on the session
id); the session stop (dialog 42 on the session id);
before connect and after disconnect sending nothing on
either path.
Verify note: verify.sh Dec 7, 2026 — ProbeHarness 2018 checks, 0 failures (section 132: 11/11); Android compile clean (pre-existing warnings only); native host tests all 0 failures; "M2 verify OK", exit 0.
Still owed: first run on a Quest.
