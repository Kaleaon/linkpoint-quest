# M6 — chat-session invite accept (step 376)

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## The gap

Steps 374/375 let the wearer open and leave a
group's chat. An invitation INTO a chat session
— a group or conference the grid invites us to
join — had no path at all: the
ChatterBoxInvitation caps event was
undispatched in this shell, so the invitation
never even reached the wearer. Survey: the
accept wire is linkpoint-base's
`ViewerSession.acceptGroupChatInvite` through
the ChatSessionRequest capability (already in
the vendored trunk's wanted list), the inbound
shape is base `parseInvitation` in IM and
voice forms, and no UI surface existed — the
group list's title-row corners were the free
slots. No trunk change, no SEAM entry.

## What landed

- `VrChatSessionInvite.kt` (pure):
  `parseChatSessionInvitation` — the base's
  `parseInvitation` field for field (IM form:
  instantmessage.message_params from_id / id /
  from_name / message; voice form: from_id /
  session_id / from_name, voice=true);
  malformed bodies decode to null, never a
  guessed invitation. `VrChatSessionInviteLog`
  — pending invitations keyed by session id,
  deduped on re-send (the base's rule), capped
  at 20, zero session/inviter records nothing,
  removal re-points the latest.
  `chatSessionAcceptBody` — {method: "accept
  invitation", session-id}, the base's
  `GroupCapsProtocol.acceptInvitationBody`
  exactly. Label and arm line: NO CHAT INV /
  CHAT INV (n) / ACCEPT?, and "CHAT INVITE
  FROM <who>: <message> - TAP AGAIN TO ACCEPT".
- `RegionConnect`: the event queue now
  dispatches ChatterBoxInvitation to the new
  `onChatSessionInvite` listener (unparseable
  dropped), and `acceptChatSessionInvite`
  POSTs the accept body to ChatSessionRequest,
  true only on a 2xx — false and posts nothing
  when not CONNECTED, no HTTP client, or no
  capability; a failed POST never throws.
- Group list: CHAT INV in the title row's left
  corner (dim NO CHAT INV while none waits,
  the count while any do, ACCEPT? lit while
  armed), DISMISS in the right corner while
  one waits. First tap arms and names the
  latest invitation on the status line; the
  armed tap accepts. Send-first, where the
  base removes first and notices failure: the
  invitation stands until the capability
  answers 2xx, and only then leaves the
  pending list and stands as a local session
  keyed by its session id (the base's
  noteSession). A failed accept says NOT SENT
  and keeps the invitation for another tap.
  The status reads CHAT INVITE ACCEPT SENT,
  never JOINED. DISMISS is local only —
  declining has no wire form in the base, and
  this shell keeps that. A fresh login starts
  a fresh pending list.
- Harness section 430, 14 checks: both decode
  forms field by field, malformed bodies,
  blank name/message, the accept body and its
  LLSD form, label states, arm lines, append /
  dedupe / zero / removal / cap, the accepted
  session standing, title-row geometry, and
  the three renders differing.

## Still owed

First run on a Quest. A pending-invitation
list view (this step answers the latest only,
older ones surface as the latest clears) and
profile picks/classifieds lists (replies
decoded, request builders only in base) are
candidate chunks. ChatterBoxSessionStartReply
remains undispatched, so a session the grid
refuses after a 2xx accept stands locally
until its traffic — or silence — tells.

## Landing

Step 376 landed on GitHub main as
`dfc1096e125d2da6d4b66d91d945f538a5e4d94a` (tree
`b5d1ca09e6b022b22b5671fcff37288c5566c64f`, verified
against the local tree). Verify: run 1 one new
check failed on a harness bound (fixed), run 2
exit 0, "M2 verify OK", all 14 new checks
PASS, 5088 total. UNVERIFIED-ON-DEVICE.
