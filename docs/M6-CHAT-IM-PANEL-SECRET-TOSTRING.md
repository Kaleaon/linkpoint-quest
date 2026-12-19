# M6 step 522 — chat / IM panel secrets never ride a toString

UNVERIFIED-ON-DEVICE.

## Survey

Steps 490–521 redacted the login,
capture, keyboard, conversation,
stored-log, script-dialog, friendship,
teleport, inventory-offer, group
notice / invite, group / classified,
membership, title, group-search,
profile, search, notes, notecard,
inventory, landmark, teleport-history,
saved-account, radar, mute-list,
object-inspect, pay, transactions,
objects, parcel, estate, media, wear,
outfit, animation, gesture, worn-mesh,
attachment-texture, render-plan,
xr / scene-draw, native-bridge facts /
session, build-config / friends and
group / inventory panel types. This
step surveyed the chat / IM panel
types named next. The earlier words
still printed names: `ChatLine` and
`ImLine` their sender, `ImSend` its
recipient, `ChatPanelState` its lines
whole plus its status and typing line,
`ImPanelState` its threads and lines
whole plus its peer name, status and
typing line, and the stored lines
their names (`StoredImLine` peer and
sender, `StoredGroupLine` group and
sender). Beside them, `VrChatLog`,
`ImThread`, `VrImLog`, the wrapped
`ChatLogRow`, `ChatSessionInviteEntry`,
`VrChatSessionInviteLog`,
`ChatSessionInvitePanelState`,
`ForceCloseChatSession`,
`ChatSessionStartReply`, `TypingEntry`
and `VrTyping` carried no override at
all, so a log, status word or bug
report interpolating one leaked who
the wearer talks with, what was said,
and who is typing. Judged public and
left alone, on the standing
precedents: `ChatSend` (already
redacted), the id / flag words
(`ChatSessionEventReply`,
`GroupChatLeave`, `GroupChatOpen`,
the typing target / action words and
`VrTypingSend`), the id sets
(typing peers, accepting sessions),
the fixed button-label words
(follow / teleport labels), the
index / object panel hit and filter
tap words, the enums, and the
non-data panel / toggle classes.
Shell-owned files only, so no SEAM
entry is owed; no vendored trunk type
is touched.

## Change

- Seven earlier words tightened:
  sender / peer / recipient / group
  names, the panels' status and typing
  lines stand redacted; the panels'
  lines and threads stand as redacted
  counts.
- Eleven new overrides: `VrChatLog`,
  `ImThread` and `VrImLog` stand their
  lines / threads as redacted counts
  with unread totals (the thread its
  peer name redacted); `ChatLogRow` its
  text redacted; the invite entry its
  inviter and message redacted, its
  log and panel state their invites as
  redacted counts (the panel its
  status redacted); the force-close
  its reason and the start reply its
  session name redacted; the typing
  entry its peer name redacted and
  the presence its entries as a
  redacted count.
- Ids, timestamps, counts, modes,
  hover and flags stay. The fields
  themselves are untouched, so the
  panels, logs and wire paths read
  the same values.

## Verification

Harness section 576, 8 checks: every
word hides its values and stands
redacted with counts / kinds / flags
while the values still reach their
fields; a list of the types hides
every value; all eighteen overrides
stand in source (eleven new, seven
tightened). No check claims a chat
or IM action ran on a headset.

## Landing

Step landed Dec 19, 2026: remote
e08b80e5872a769fb5967b6796755918fd252412,
tree cef4bfae5286c02e169bbb7d39b1363769747f2e
verified local = remote, sync gate
OK, standing 422 on ref-create,
patch_ref 200, head re-read
separately. Verify: first fixed
verify.sh run passed section 576 with
eight stale name / override-count
checks in the earlier chat / IM /
stored-log sections (updated); the
rerun was interrupted by a runtime
restart during harness compile; the
next passed the harness with one
unrelated timing flake (kick
mid-handshake); the last harness all
PASS (6906 checks) + Android compile
passed, native exit 127 (NDK gone).
This step touches no native code.
UNVERIFIED-ON-DEVICE.
