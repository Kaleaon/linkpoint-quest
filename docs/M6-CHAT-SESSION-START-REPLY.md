# M6 — chat-session start reply (step 378)

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## The gap

Steps 374/376/377 let the wearer open a
group's chat and accept an invitation into
one, but the simulator's answer — the
ChatterBoxSessionStartReply caps event — was
undispatched. The status could only ever say
OPEN CHAT SENT - GRID DECIDES / CHAT INVITE
ACCEPT SENT, and a session the grid refused
stood locally in silence: it read CHAT OPEN
and refused a retry the grid had never
actually blocked. No new wire, no trunk
change, no SEAM entry: the event already
arrived on the queue; only the dispatch was
missing.

## What landed

- `VrChatSessionStartReply.kt` (pure): the
  parse is linkpoint-base's
  `GroupStore.applySessionStartReply` field for
  field — session_id required, success only
  when literally true, temp_session_id,
  session_info.session_name. Two deliberate
  differences, both standing shell idioms: the
  zero session id decodes to null (never a
  session for nobody; the base accepts it) and
  a zero temp id reads as absent.
- `GroupSession.joinState`, three states a
  Boolean could not separate: JOINED (the
  default — traffic-created and restored
  sessions are proven by their lines and never
  read unjoined; the persisted store is
  lines-only and carries no state field),
  PENDING (opened/accepted locally, answer
  still out — a second start still refuses),
  REFUSED (the reply said no — the retry is
  offered). A line arriving in a pending or
  refused session flips it JOINED: traffic is
  the grid's own proof.
- Apply: success confirms JOINED under the
  real id, a temp-keyed session remapping with
  lines, unread, name and group id intact, the
  reply's name naming it and no name keeping
  the standing one, the latest pointer
  following a remap. An unknown session on
  success is created joined, named and latest,
  as the base creates it — the grid says we
  are in a conversation this login never noted
  (another viewer, a restart), and a joined
  session the log cannot show would be a lie
  by omission. Its group id is the session id,
  the one address the reply carries and the
  base's own implicit shape; sessions traffic
  created keep their wire group id, never
  assumed equal. Both ids standing: the real
  session wins, the temp entry goes (the
  base's resolution; merging lines would invent
  an interleaving).
- Failure names the refusal on the status
  (CHAT SESSION REFUSED, session named when
  known; JOINED is said only on success). An
  empty refused session drops outright, latest
  repointing — nothing was said in it, and
  standing empty it would block the retry. A
  refused session with lines stands marked
  REFUSED, history kept (the base keeps its
  marked session too); `hasOpenSessionForGroup`
  reads it as no open chat, so OPEN CHAT
  offers the retry and `openedGroupChat`
  re-opens it in place, lines intact, PENDING
  again. An unknown failure creates nothing —
  no conversation to mark, and an empty refused
  entry would only block and confuse; the
  refusal still surfaces.
- Dispatch: RegionConnect decodes the event
  and hands it to the activity, which applies
  it to the group log, lands the outcome on
  the group and membership status lines (the
  surfaces the open and the accept wrote SENT
  to), and writes the persisted log through so
  a dropped or renamed session does not
  resurrect stale. The membership detail/list
  session marks, OPEN CHAT and LEAVE CHAT all
  read `hasOpenSessionForGroup` now.
- Harness section 432, 14 checks: full parse,
  missing/mistyped/zero ids, literal-true
  success, pending vs joined defaults, success
  confirm + naming + standing name, temp remap
  (lines/unread/name/group/latest), both-ids
  resolution, unknown success creation, empty
  failure drop + latest repoint + retry,
  lines failure REFUSED + re-open, unknown
  failure no-op, traffic re-proving joined,
  status lines.

## Still owed

First run on a Quest.
ChatterBoxSessionEventReply and
ForceCloseChatterBoxSession remain
undispatched (the base re-joins on a failed
session event and forgets a force-closed
session with its reason — the natural next
chunk). Profile picks/classifieds lists
(replies decoded, request builders only in
base) remain a candidate chunk.

## Landing

Step 378 landed on GitHub main as
`10f52bdb91b3f90e58e37a48baa22667aceddc42` (tree
`a8d507d4ba4600da11622cfd9f76608443be4871`, verified
against the local tree). Verify: one run exited 0,
"M2 verify OK", all 14 new checks PASS, 5116 total.
UNVERIFIED-ON-DEVICE.
