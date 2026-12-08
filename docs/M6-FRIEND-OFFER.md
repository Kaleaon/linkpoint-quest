# M6, step 80 — offer friendship from VR (Dec 7, 2026)

Landed Dec 7, 2026 (remote `01d202b89a0a6a520fe596bc98fcf69b9b0cb3e2`). Still UNVERIFIED-ON-DEVICE: nothing here has
run on a Quest.

The viewer could answer friendship offers (steps 10/11:
receive, log, ACCEPT / DECLINE) and could end a friendship
(step 50: REMOVE), but it could never start one — a wearer
meeting someone in-world had no way to ask them to be
friends. This step closes the gap: the profile view's ADD
FRIEND sends the offer, and the grid's answer joins the
accepter to the friends list.

## What landed

- The pure-Kotlin offer model
  (`app/linkpoint/quest/xr/VrFriendshipOffer.kt`):
  `FRIEND_REQUEST_DEFAULT_MESSAGE` ("Would you like to be
  my friend?") is the flat viewer's
  `ViewerSession.sendFriendRequest` default, verbatim;
  `friendRequestMessageToSend` reads a blank draft as that
  default — never a refusal — and truncates an over-long
  draft to `FRIEND_REQUEST_MAX_LENGTH` (254, the lure's
  cap, one rule for both typed offer messages — the wire
  itself would carry more, the IM text rides `str2`, so
  the cap is a UI decision, not a wire limit), so the
  message the wearer sees is the message the grid gets.
  `FriendRequestSend.toOutgoing` builds the offer: a
  reliable ImprovedInstantMessage, dialog
  `ImDialog.FRIENDSHIP_OFFERED` (38), carrying the message
  (trimmed, the base's rule) and our name — with a fresh
  random UUID as the IM session id, the transaction id the
  grid matches the answer to, never the deterministic 1:1
  session id, so the offer can never land in a chat thread.
- The pure-Kotlin answer model (same file):
  `friendshipAnswerOf` reads a decoded
  `Incoming.InstantMessage` as a `FriendshipAnswer` — dialog
  39 accepted, dialog 40 declined, anything else null — with
  a blank sender reading "Resident" (the chat log's
  fallback). A 1:1 message, a group line, a typing notice,
  an inventory offer, a fresh friendship offer — none of
  them answers an offer we sent.
- `VrFriends.withAcceptedFriend`
  (`app/linkpoint/quest/xr/VrFriends.kt`): an accept joins
  the accepter to the list (or updates their entry) —
  online, with see-online granted both ways, exactly as the
  flat viewer's `ViewerSession.onInstantMessage` records a
  dialog-39 answer (LibreMetaverse's accept arm; OpenSim
  stores CanSeeOnline both ways at creation).
  `FRIEND_RIGHT_SEE_ONLINE` (1) is the base's
  `FriendRights.SEE_ONLINE`, bit 0 — the only right a fresh
  friendship starts with. A stranger's accept is still a
  friend: the grid only sends dialog 39 for an offer we
  sent, so the accepter is never a stranger to this list —
  unlike an OnlineStatus, which never invents a friend.
- The region connect's `onFriendshipAnswer` listener +
  `offerFriendship` (`RegionConnect`): the connect delivers
  every dialog-39/40 ImprovedInstantMessage to the listener
  (the 1:1 log ignores dialogs 39/40, the answer model
  ignores everything else — each listener is the filter for
  its own model). An answer is the grid's reply to an offer
  we sent, never a new arrival: it is not a chat line, not
  an offer, and never lands in any log. `offerFriendship`
  sends the `FriendRequestSend` outgoing and returns false,
  sending nothing, when not CONNECTED, with no circuit, or
  when the target is ourselves — the base refuses
  befriending ourselves. Both builders were already in the
  vendored trunk (`Messages.instantMessage`,
  byte-identical to linkpoint-base's), so no SEAM entry is
  owed.
- The `FRIEND_MESSAGE` keyboard field
  (`app/linkpoint/quest/xr/LoginFormPixels.kt`): no form
  rect (the keyboard opens on it from the profile view,
  never from a form tap), label "MESSAGE" — a separate
  field from LURE_MESSAGE so the two offer messages never
  share state.
- The profile view's friend-request arm (`QuestVrActivity` +
  `VrProfilePanel.kt`): `friendRequestArmed` /
  `friendRequestDraft` / `friendRequestCursor` (loop-thread
  only, like the lure arm); the first ADD FRIEND tap latches
  the arm and opens the VR keyboard on FRIEND_MESSAGE,
  prefilled with the flat viewer's default; DONE returns
  with the draft standing and the status naming the message
  to send ("REQUEST: <message>"); the second tap sends the
  offer. A peer already on the friends list refuses with
  "ALREADY FRIENDS" — the button reads "FRIEND" then, so
  the tap is the answer, not a second offer; offering
  ourselves refuses with "CANNOT ADD YOURSELF"; a send with
  nowhere to go stays armed with "NOT CONNECTED". A sent
  offer disarms, clears the draft, and says "REQUEST SENT"
  — the answer itself arrives asynchronously on the
  dialog-39/40 listener: an accept joins the accepter to
  the friends list (the friends view's badge rises, and
  their name resolves when the list opens, the step-39
  lookup), a decline is only a notice, and the flat status
  line reads "— <name> ACCEPTED YOUR FRIEND REQUEST" or
  "— <name> DECLINED YOUR FRIEND REQUEST" until a fresh
  login clears it (the step-50 notice's shape). The arm
  disarms and clears on BACK, on the chat panel closing,
  and on a fresh login, so a standing message can never
  fire later by surprise. The member-detail profile (M6 step
  67) rides the same dispatch, so the arm works from a
  member's profile too.
- The composer row is quarters now — OFFER TELEPORT / MUTE
  / PAY / ADD FRIEND — with the labels stepped down one
  size (composer type, not value type) so "OFFER TELEPORT"
  still fits its quarter. The three existing buttons keep
  their order and their behaviour; only their rects and
  label size move.

## What is NOT here

- Offering friendship from anywhere but the profile: the
  radar row and the IM thread view have no ADD FRIEND
  button — the profile is where the wearer meets the
  resident (one button, one resident, no ambiguity), the
  same rule step 47 set for lures. The friends list gained
  its ADD button in step 104 (docs/M6-FRIEND-ADD-BY-NAME.md):
  the wearer types the name, the shell resolves it (cache
  first, then a people-directory search), and the offer
  goes out with the flat viewer's default message.
  Offering by typing a name is no longer a later chunk.
- A mute coupling: offering friendship to a muted resident
  is not refused, and their answer is never muted away —
  the answer completes an offer we sent, so it is not a
  new arrival to suppress (the step-53 filters cover
  arrivals, not completions). Muting the peer after
  offering does not swallow their answer.
- Friend rights management: the accept grants see-online
  both ways (the grid's rule at creation) and the entry
  keeps the login reply's rights until then — changing
  rights from VR (GrantUserRights) landed as step 88
  (docs/M6-FRIEND-RIGHTS.md), and the offer flows naming
  the rights they ask for landed as step 105
  (docs/M6-FRIEND-OFFER-RIGHTS.md): the inbound detail
  carries a RIGHTS line, the armed status names the right
  beside the message, and both send confirmations read
  "REQUEST SENT - SEE ONLINE ON ACCEPT".

## Verification

ProbeHarness section 134 (14 checks, harness 2040 total):
the message (blank → default, typed through, over-long
truncated), the wire (the dialog-38 body field-for-field
with a fresh random IM session id — two builds differ,
neither equals the deterministic 1:1 session id — and the
148-byte default-message body on the connect), the connect
(the offer send incl. self / dead-circuit / pre-connect
refusals, the 39/40 delivery to `onFriendshipAnswer`, the
38-offer not reaching it, the silent drop without a
listener), the answer (39 accepted / 40 declined / other
dialogs null / blank name "Resident"), the friends merge
(new friend joins online with see-online both ways, an
existing entry upgrades), the field (FRIEND_MESSAGE: no
form rect, "MESSAGE", not a form field), and the panel
(the quarters hit test incl. the three gaps, ADD FRIEND
teal / lit while armed / "FRIEND" dim while a friend). The
section-101 offer probe and the section-103 hit test moved
to the new quarter centres with the row. The Android
compile + NDK compile + host probes + M2 verify ride
`verify.sh`, as usual. First run on a Quest is still owed.
