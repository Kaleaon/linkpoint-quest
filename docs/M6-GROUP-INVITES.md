# M6, step 51 — group invitations: receive + answer (Dec 6, 2026)

Landed Dec 6, 2026 (remote 9fe06e0ae57d0b536112516aac87bf2b9b6dada8). Still UNVERIFIED-ON-DEVICE:
nothing here has run on a Quest.

The flat viewer has group invitations: another resident invites you
to join their group, and you answer yes or no. VR had the group
conversations themselves (steps 5–6: sessions + view) and the friends
surface (steps 10–11, 39, 50), but no way to receive or answer an
invitation to join a group. This step closes the gap: the invite log,
the invite view with ACCEPT / DECLINE, and both answer halves — the
online IM and the offline capability.

## What landed

- The pure-Kotlin `VrGroupInviteLog` model
  (`app/linkpoint/quest/xr/VrGroupInvite.kt`): one
  `GroupInviteEntry` per invitation — the log key (the wire session
  id, or the group id when the invitation arrived offline), the
  group id, the inviting member's name, the message text, the
  membership fee, the role id, the transaction id (null offline),
  the offline flag, the answer state — built by `appendIncoming`
  from the decoded `Incoming.InstantMessage` with dialog
  `ImDialog.GROUP_INVITATION` (3), nothing invented: a blank
  sender reads "Resident" (the chat log's fallback), a
  re-invitation carrying a real name upgrades a "Resident" entry
  and a blank name never overwrites a real one, a blank message
  still stands (the display falls back to the sender alone). The
  bucket decodes through the trunk's
  `Messages.parseGroupInvitationBucket` (never re-derived). The
  log caps at `GROUP_INVITE_MAX_ENTRIES` (20), oldest dropped;
  `listedInvites` puts the latest first, then newest-created
  first; `markAnswered` moves PENDING → ACCEPTED / DECLINED once,
  and a second answer is a no-op. A re-invitation of an unanswered
  session replaces the entry; a re-invitation of an answered
  session is ignored — the answer stands, and answering twice
  would join twice. `GroupInviteSend.toOutgoing` builds the online
  answer: a reliable ImprovedInstantMessage to the group, dialog
  35 accept / 36 decline, on the invitation's session id as the
  transaction id, carrying the literal from-name "name" and text
  "message" — the flat viewer's `respondToGroupInvite` quirk
  (LibreMetaverse's handler copies it), kept exactly. An offline
  invitation builds NOTHING — there is no IM answer without a
  transaction id — so `toOutgoing` returns null for one, and the
  capability half answers it instead.
- The region connect's `onGroupInvite` listener +
  `answerGroupInvite` + `answerOfflineGroupInvite`
  (`RegionConnect`): the connect delivers every dialog-3
  ImprovedInstantMessage to the listener (the 1:1 log ignores
  dialog 3, the invite log ignores everything else — each
  listener is the filter for its own model). Dialogs 35/36
  (`GROUP_INVITATION_ACCEPT` / `GROUP_INVITATION_DECLINE` — what
  the grid sends the *inviter* when an invitation they sent is
  answered) go nowhere: the flat viewer ignores them, and this
  shell follows it. `answerGroupInvite` sends the `GroupInviteSend`
  outgoing and returns false, sending nothing, when not CONNECTED,
  with no circuit, or for an offline invitation (no IM answer
  exists for one). `answerOfflineGroupInvite` posts
  `{group: <group id>}` as LLSD to the AcceptGroupInvite /
  DeclineGroupInvite capability and returns true when the
  capability answers 2xx with `success` not false (a reply with
  no `success` key counts as a success — the base's rule, only an
  explicit false refuses); it returns false, posting nothing, for
  an online invitation, when not CONNECTED, with no HTTP client,
  or when the region offers neither capability — and a failed POST
  (non-2xx, `success: false`, a malformed reply, a transport
  error) also returns false, never throws except on cancellation,
  so the entry stays PENDING and the wearer can answer again.
  Both builders were already in the vendored trunk
  (`Messages.instantMessage` + `Messages
  .parseGroupInvitationBucket`, byte-identical to linkpoint-base's),
  so no SEAM entry is owed.
- The invite view (`app/linkpoint/quest/xr/VrGroupInvitePanel.kt`):
  the invite list + one invitation's detail on the same quad
  panel — FROM / MESSAGE / FEE ("L$ 300", or "FREE" when joining
  costs nothing) / STATUS, with ACCEPT and DECLINE on the offer
  detail's answer row (the friend detail's layout, so the two
  answer views can never drift) and BACK under them — reached
  from the group view's INVITES button (bottom-left of BACK,
  mirroring the IM list's FRIENDS button; the chat view is full,
  and the group view is the groups hub), badged with the
  unanswered count. The activity's `groupInviteLog` /
  `groupInviteOpen` / `groupInviteSessionId` /
  `groupInviteStatus` (+ pixel cache) + the pixels-provider branch
  + the click-dispatch branch + `answerGroupInvite` (online: the
  sync circuit send; offline: the capability POST on the region
  scope, the buttons dimmed while it is in flight —
  `groupInviteAnswering` guards a second tap in that window — and
  the entry marked only after the POST lands, "NOT SENT" when it
  never does) + `groupInviteLine()` on the flat status line + the
  fresh-login clear + the close with the chat panel. An answered
  invitation still opens — the wearer can see what they answered
  — but its buttons draw dimmed and are inert, so answering twice
  can never join twice.
- The group view's INVITES button (`VrGroupPanel.kt` +
  `VrImPanel.kt`): `ImPanelLayout.invitesButton` (bottom-left of
  BACK, the form's button rect — the hit test does not cover it,
  the activity checks the rect first on the group list only, the
  same discipline as FRIENDS on the IM list) + `GroupPanelState
  .inviteCount` carrying the badge + the LIST-mode renderer
  drawing it teal, badged "INVITES (n)" while any invitation
  waits.

## Honesty notes

- The bucket: the trunk's `parseGroupInvitationBucket` decodes
  `[S32 feeBE][UUID roleId?][U8 useOfflineCap?]` — the fee, then
  the role id when the bucket carries one, then the cap flag. The
  base decodes strictly 20 bytes (fee + role) and drops anything
  else; the trunk's decoder is more lenient — it also reads the
  4-byte fee-only and 5-byte fee+cap-flag shapes its own encoder
  produces — and this shell consumes the trunk's decoder, never
  re-deriving it. The one shape the shell still drops is a bucket
  shorter than 4 bytes: it carries no fee at all, so there is
  nothing to show and nothing to answer — the base drops it too.
  The bucket's `useOfflineCap` flag does NOT drive the answer
  path: the base keys offline on the transaction id (none) + the
  IM's offline flag, and the grid's real invitations are the
  20-byte shape without the flag — the flag is the trunk's own
  extension, and following it would answer a live invitation over
  HTTP.
- The group's NAME is not in the invitation: the grid sends the
  group's id, the inviter's name, the message, the fee and the
  role id — no display name. The view shows the inviter, the
  message and the fee, and never invents a group name; the name
  arrives through the group-profile lookup (step 52,
  docs/M6-GROUP-PROFILE.md), which asks the dataserver for it
  once per group per login.
- Resident mute landed as step 53
  (docs/M6-MUTE-RESIDENT.md), but this log still does
  not filter invitations from muted residents: the
  invitation carries the inviter's name only, never
  their id — the wire's from-agent id is the group id
  — so there is no id to match. The wearer can still
  mute the inviter from their profile; the invitation
  itself stays until answered or dismissed.
- An offline invitation's answer is one POST, never retried, and
  the entry stays PENDING until the capability answers — the
  wearer can tap again after a "NOT SENT". An online invitation's
  answer is one reliable IM, sent exactly once: the activity marks
  the entry only after the send returns true.

## Verification

Host-verified by ProbeHarness section 105 (25 checks, harness
1695 total): the bucket shapes (20-byte fee+role, 4-byte fee-only,
5-byte cap-flag — the flag never marking offline), the dialog-3
filter, the self-ignore, the "Resident" fallback + upgrade, the
short-bucket drop, the answered re-offer ignore / unanswered
refresh, the offline key-by-group-id + online key-by-transaction-id,
the 20-entry cap, the fee line, the dialog-35/36 send with
"name"/"message" + the transaction id, the null send for an offline
entry, the IM log ignoring dialog 3, the connect delivering dialog 3
to `onGroupInvite` (and 35/36 nowhere) + the drop without a listener,
the connect's `answerGroupInvite` (reliable dialog 35, refusing an
offline entry and a dead circuit), the connect's
`answerOfflineGroupInvite` (the `{group}` POST to the Accept cap,
the Decline cap, false with no cap / non-2xx / `success: false`),
the list + detail hit tests, the ACCEPT teal / dimmed / answering
render, the INVITES button teal + badge, and the empty-hint / row
render. Still owed: first run on a Quest.
