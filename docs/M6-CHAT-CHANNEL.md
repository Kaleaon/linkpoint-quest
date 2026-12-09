# M6, step 158 — chat on a channel from VR (Dec 9, 2026)

Dec 9, 2026 (remote a7cd0965). The composer could only ever send
public chat: `ChatSend` already carried a channel and
`RegionConnect.sendChat` already took one, but the parse
never produced a non-zero channel, so a scripted object
listening on a channel — a greeter, a tip jar, a HUD
controller, a vendor — was unreachable from VR. The wearer
could answer a script dialog's textbox (step 29), which
chats on the dialog's channel, but could not start a
channel conversation of their own. No new wire rides this
step, no trunk file changes, so no SEAM entry is owed.

The parse takes Lumiya's `SendLocalChatMessage` rule
(`SLAgentCircuit.java`, the decompiled Lumiya tree in this
workspace): a leading "/<digits>" is the channel, the rest
is the text, sent as SAY on that channel. Lumiya scans the
digits after the slash, parses them as an int, and trims
the rest; a failed parse leaves the text untouched on
channel 0. The shell follows that shape with its own
empty-send rule on top: a bare "/5" sends nothing, where
Lumiya would send an empty message on channel 5 — the
shell refuses empty sends everywhere (the base's
`sendChat` refuses them too), so the divergence is the
shell's rule, not an oversight.

A channel send is script traffic, never public chat. The
simulator echoes nothing on a non-zero channel, so logging
an own line would claim a public line that was never said:
the activity logs nothing and confirms the send on the
view's status line instead ("SENT ON CHANNEL 5"), the
dialog textbox's "SENT" (step 29). Nothing is written to
the per-account chat-log store either — a channel send is
not a chat line, and the store keeps only the log. The
base's own rule agrees in shape: non-zero channels bypass
its CmdLine interceptor entirely (`sendChatLine`, D65.15)
— channel traffic is a separate path from public chat
commands.

## What landed

- `VrChat.kt`: `ChatSend.parse` tries the channel form
  first — `channelSendOf` scans the digits after the slash
  (`toIntOrNull`, so an overflowing number is not a
  channel form), trims the rest, and returns a SAY send on
  that channel, or null when there are no digits, when the
  number overflows, or when no text follows the digits.
  `isBareChannel` keeps a bare "/5" silent: a null from
  `channelSendOf` also means "not a channel form", so
  without it the parse would fall through to the verbatim
  SAY and send "/5" as public chat — the one failure the
  first verify run caught, fixed here with no other change.
  An overflowing bare number is not a bare channel, so it
  still goes out verbatim, Lumiya's failed-parseInt rule.
  No space is needed after the digits ("/5hello" sends
  "hello" on channel 5); a non-digit after the digits is
  just text ("/5x hello" sends "x hello" on channel 5);
  a negative channel ("/-1 hello") is not a channel form
  — Lumiya scans digits only, so the minus is not a digit
  — and goes out verbatim as SAY on channel 0, the same
  as any unknown "/command". The "/shout", "/whisper" and
  "/me" commands are checked after the channel form, so
  they keep their kinds and channel 0, and a channel form
  never re-parses its own text ("/5 /me waves" sends the
  literal "/me waves" on channel 5). `toOutgoing`
  already carried the channel, so no wire change was
  needed.
- The activity (`QuestVrActivity.kt`): `sendChatDraft`
  branches on the parsed channel — a non-zero channel
  sets the view's status to "SENT ON CHANNEL n" and logs
  nothing (no `appendOwn`, no store write-through); a
  channel-0 send keeps the old path exactly (own line
  logged at once, store written through, status cleared).
  The draft still clears either way. The `CHAT_CHANNEL_PUBLIC`
  import joins the activity's explicit xr imports.

## What is NOT here

- Combining a channel with /shout, /whisper or /me:
  "/5 /shout hello" sends the literal text on channel 5,
  it does not shout on channel 5. A script listening on
  a channel hears the text as typed; the chat type is
  always SAY on a channel send, Lumiya's rule.
- A channel send appearing in the chat log or the
  per-account store: it is script traffic, and the log
  keeps only public chat.
- First run on a Quest.

## Verification

ProbeHarness section 212 (11 checks, harness 2878 total):
the channel form ("/5 hello" → SAY, chatType 1, channel
5; "/5hello" with no space; "/0 hello" as public chat;
"/05 hello" reading channel 5), the refusals (a bare "/5"
sends nothing; an overflowing channel and a negative
channel going out verbatim as SAY on channel 0), the
verbatim rest ("/5 /me waves" and "/5x hello"), the
commands surviving ("/shout", "/whisper", "/me" keeping
their kinds on channel 0), and the wire (a parsed
"/5 hello" building a reliable ChatFromViewer with the
s32 channel reading 5). The Android compile + NDK
compile + host probes + M2 verify ride `verify.sh`, as
usual. First run on a Quest is still owed.

## Still owed

- First run on a Quest.
- The Asset Blacklist, per-account and persisted, only if Joe
  wants it (step-150 doc).

## Next

Unlisted — the composer now reaches scripted objects on
their own channels; the next genuinely workable M6 piece
is the next run's call.
