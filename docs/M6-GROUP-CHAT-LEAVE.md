# M6 — group chat leave (step 375)

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## The gap

Step 374 let the wearer start a group's chat;
nothing let them leave one short of leaving
the group itself (step 54 drops the session as
a side effect of resigning membership). A chat
opened by mistake, or a busy group the wearer
wants quiet while staying a member, had no
exit — the session stood in the group list for
the whole login, unread climbing. The
membership detail offered OPEN CHAT left of
BACK with the right footer slot empty.

No new wire, no trunk change, no SEAM entry:
dialog 18 (the vendored trunk's
`ImDialog.SESSION_LEAVE`; linkpoint-base names
the same code SESSION_DROP) and the
`instantMessage` builder were already vendored,
and the shape is linkpoint-base's
`ViewerSession.leaveGroupChat` field for field.

## What landed

- `VrGroupChatLeave.kt` (pure): `GroupChatLeave`
  — a reliable ImprovedInstantMessage, dialog
  18, empty text, empty binary bucket,
  addressed to the group with the group id
  also as the IM session id, our avatar name
  as fromName (the base's shape exactly).
  `groupChatLeaveRefusal` in field order (no
  group / zero group / NO CHAT OPEN),
  `groupChatLeaveLabel` (LEAVE CHAT, then NO
  CHAT), `GROUP_CHAT_LEAVE_SENT_LINE`, and
  `VrGroupLog.leftGroupChat`: every session
  addressed to the group drops, lines with it,
  latest re-pointing to the newest remaining
  session — the base's `forgetSession` over
  step 54's `withoutGroup`, reused rather than
  re-derived; no session or the zero group is
  a no-op. A later dialog-17 line from the
  group re-creates the session fresh.
- Membership detail: LEAVE CHAT right of BACK
  in the footer band (the mirror of OPEN CHAT,
  the slot step 374 left empty — no existing
  rect moves), teal while a session stands,
  dim NO CHAT once none does, read from the
  row's live session word the same frame, so
  the pair flips together.
- `RegionConnect.leaveGroupChat`: send-first,
  false when not CONNECTED; the activity drops
  the local session only on a sent leave, so
  NOT CONNECTED never reads as a left chat,
  and writes the persisted log through on the
  drop so a restart does not resurrect a left
  chat. The status reads LEAVE CHAT SENT -
  GRID DECIDES, never LEFT: no reply is
  dispatched in this shell, so nothing claims
  the grid confirmed. Membership is untouched.
- Harness section 429, 12 checks: the wire
  shape field by field, refusal order, label
  and sent line, session and lines dropping
  with latest clearing, a session keyed away
  from the group id dropping too, another
  group surviving with latest re-pointing,
  no-session and zero-group no-ops, open →
  leave → open standing fresh, a later group
  line re-creating the session, detail hit
  geometry, and the two renders differing.

## Still owed

First run on a Quest. Accepting a chat-session
invitation (ChatSessionRequest) remains
unbuilt; profile picks/classifieds lists
(replies decoded, request builders only in
base) are a candidate chunk.

## Landing

Step 375 landed on GitHub main as
`83442d0877760368c1b8e2a58516afc0b5ffe28e` (tree
`4d0ec2d1ac515a0a9616d7b3e3e755d2f3a81d90`, verified
against the local tree). Verify: one run, exit 0,
"M2 verify OK", all 12 new checks PASS, 5074
total. UNVERIFIED-ON-DEVICE.
