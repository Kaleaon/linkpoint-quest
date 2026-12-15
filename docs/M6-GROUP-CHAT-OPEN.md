# M6 — group chat open (step 374)

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## The gap

Survey angle: the ~21 remaining never-called
`Messages` builders are all surveyed drops
(sale/parcel money, guessed-flag writes,
no-surface picks/agent-data/estate,
rez/object-add/land chunks, the objectDelete
duplicate, appearance risk, soundTrigger), so
this step surveyed inbound/caps surfaces
instead. The unused caps are voice
(ParcelVoiceInfo/Provision/VoiceSignaling/
SpatialVoiceModeration — a whole voice stack),
material writes (ModifyMaterialParams),
notecard/script task uploads (no grounded
uploader shape in this tree or base), and
ChatSessionRequest (accept-invitation only in
base). The genuine gap beside them: a group
session only ever appeared when another member
spoke first — dialog 17 creates it in
`VrGroupLog.appendIncoming`, and the membership
detail offered ACTIVATE / NOTICES / PAY /
LEAVE / MEMBERS / ROLES / TITLE but no chat.
The wearer could reply in a group chat but
could never start one; a quiet group's chat
was unreachable from VR.

No new wire, no trunk change, no SEAM entry:
dialog 15 (`ImDialog.SESSION_GROUP_START`) and
the `instantMessage` builder were already
vendored, and the shape is linkpoint-base's
`ViewerSession.openGroupChat` field for field.

## What landed

- `VrGroupChatOpen.kt` (pure): `GroupChatOpen`
  — a reliable ImprovedInstantMessage, dialog
  15, empty text, empty binary bucket,
  addressed to the group with the group id
  also as the IM session id, our avatar name
  as fromName (the base's shape exactly).
  `groupChatOpenRefusal` in field order (no
  group / zero group / CHAT ALREADY OPEN),
  `groupChatOpenLabel` (OPEN CHAT, then CHAT
  OPEN), `GROUP_CHAT_OPEN_SENT_LINE`, and
  `VrGroupLog.openedGroupChat`: an empty
  session keyed by the group id, named when
  the grid gave a name, standing as latest —
  a session already standing under any key is
  returned unchanged (opening never duplicates
  or re-keys a conversation), and the zero
  group opens nothing. The empty session has
  no lines, so the persisted log (lines only)
  does not resurrect an unspoken-to chat after
  a restart.
- Membership detail: OPEN CHAT left of BACK
  in the footer band (the list's PREV rect,
  free on the detail — no existing rect
  moves), teal while no session stands, dim
  CHAT OPEN once one does, read from the
  row's live session word the same frame.
- `RegionConnect.openGroupChat`: send-first,
  false when not CONNECTED; the activity
  creates the local session only on a sent
  open, so NOT CONNECTED never reads as an
  open chat. The status reads OPEN CHAT SENT
  - GRID DECIDES, never JOINED: the
  simulator's ChatterBoxSessionStartReply caps
  event is not dispatched in this shell, so
  nothing claims the grid confirmed. Replies
  and our first line land in the opened
  session through the standing dialog-17
  paths.
- Harness section 428, 12 checks: the wire
  shape field by field, refusal order, label
  and sent line, empty named latest session,
  blank-name fallback, standing-session and
  zero-group no-ops, a second group beside
  the first, a reply and an own first line
  landing in the opened session, detail hit
  geometry, and the two renders differing.

## Still owed

First run on a Quest. Leaving a chat session
(dialog 18) and accepting a chat-session
invitation (ChatSessionRequest) remain
unbuilt; profile picks/classifieds lists
(replies decoded, request builders only in
base) are a candidate chunk.

## Landing

Step 374 landed on GitHub main as
`8905e4bd62308a40ad80bde89637fe80cc6d2fbd` (tree
`b200e0d9d6be8537fe1e114bc5b2bf1489d2b792`, verified
against the local tree). Verify: one run, exit 0,
"M2 verify OK", all 12 new checks PASS, 5062
total. UNVERIFIED-ON-DEVICE.
