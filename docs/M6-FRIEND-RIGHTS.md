# M6, step 88 — friend rights from VR (Dec 7, 2026)

Remote: 61f237888fb47b48b6da441d145dfa6d2abe8c55.

The friends list (step 39) showed who is online and opened
their IM thread, and step 50 let the wearer remove a friend
— but the rights the wearer grants each friend (SEE ONLINE /
SEE ON MAP / MODIFY OBJECTS) were numbers the list carried
and never showed, and changing them needed the flat viewer.
This step closes that gap: a RIGHTS arm on the friends list
opens a rights editor for one friend, three toggle rows and
an APPLY, and the whole new set goes out as a reliable
GrantUserRights (Low 320) with the base's `setFriendRights`.
The grid's ChangeUserRights (Low 321) echoes the change back
— our own grant, or a friend's change to what we hold over
them — and the local record follows the echo, never the send.
Still UNVERIFIED-ON-DEVICE: nothing here has run on a Quest.

## What landed

- The pure-Kotlin `FriendRightsDraft` model
  (`app/linkpoint/quest/xr/VrFriendRights.kt`): the three
  rights as bits — SEE ONLINE 1 (already in `VrFriends.kt`),
  SEE ON MAP 2, MODIFY OBJECTS 4, ALL 7 — with
  `friendRightLabel` (the three names, null for anything
  else) and `friendRightsWords` (the granted bits joined in
  order, "NONE" when empty). A draft seeds from a
  `FriendEntry` (`fromEntry`), keeps the stored given + has
  beside the draft, `toggle(bit)` flips one bit (an unnamed
  bit is a no-op, never a corrupt draft), `differs` is true
  exactly while the draft stands off the stored given, and
  `reseed` takes a fresh stored pair — the echo's truth —
  resetting the draft to it.
- `VrFriends.withFriendRightsChanged`
  (`app/linkpoint/quest/xr/VrFriends.kt`): the base's
  `applyFriendRights` rule, ported to the shell's model. A
  block naming a friend sets that friend's `rightsGiven`; a
  block naming us sets the packet's granter's `rightsHas`
  (a friend granting us something changes what we hold over
  them); ids that are not on the list are ignored, and a
  change that moves nothing returns the same instance.
- The friend-rights editor (`VrFriendRightsPanel.kt`): a
  sub-view of the friends list, over the list like the
  profile sits over the IM thread. NAME row, three toggle
  rows (row 1 SEE ONLINE, row 2 SEE ON MAP, row 3 MODIFY
  OBJECTS — ON/OFF words plus brightness, so brightness is
  never the only signal), a read-only "THEY GRANT US"
  line naming what the friend grants us, APPLY on the
  `friendsButton` rect (lit exactly while the draft differs
  from the stored set), BACK centred. The hit test covers
  the three toggle rows, APPLY, BACK, and nothing else —
  row 0 (the NAME row) and row 4 are null, and the gap
  between the rows and the footer is null.
- The friends list's RIGHTS button
  (`VrFriendListPanel.kt`): bottom-right of BACK, the
  membership / next-button mirror rect
  (`PanelRect(0.7188f, 0.7656f, 0.2344f, 0.0859f)`), teal,
  lit while the rights arm is latched.
- The wire (`core/net/Wire.kt` + `core/net/Messages.kt`):
  `Msg.ChangeUserRights` (Low 321), ported from
  linkpoint-base — the vendored trunk carried the 320 id
  (`Msg.GrantUserRights`) but no 321 id and no builder for
  either — docs/SEAM.md. `grantUserRights` builds the
  53-byte body (AgentData 32 + count 1 + friend id 16 +
  the whole new set as S32 4), the base's shape
  field-for-field. `Incoming.FriendRightsChanged`
  (granter id + the changed pairs) + its decode arm read
  the count byte, then one uuid + S32 per block.
- The region connect's `setFriendRights` + the
  `onFriendRightsChanged` listener (`RegionConnect`): the
  send refuses unknown bits outside ALL (the base's guard)
  and false when not CONNECTED or with no circuit; the
  listener delivers the decoded change, and a missing
  listener drops it without affecting the connection.
- The activity wiring (`QuestVrActivity.kt`): the RIGHTS
  arm latches from the list (status "TAP A FRIEND FOR
  RIGHTS"), a row tap with the arm latched opens the
  editor for that friend, and REMOVE and RIGHTS are a
  two-way radio — latching one disarms the other, so a
  standing arm can never fire the wrong action. APPLY
  sends through `setFriendRights` — an unchanged draft
  refuses ("RIGHTS UNCHANGED"), a send with nowhere to go
  says "NOT CONNECTED" and leaves the draft standing, a
  successful send closes the editor and says "RIGHTS
  SENT" on the list's status line. The echo listener
  re-seeds an open editor from the new stored rights (the
  grid is the truth) or closes it when its friend left the
  list. The chat-panel close and the fresh-login clear both
  drop the arm, the draft, and the status with the list
  they name.

## Verification

Host-verified by ProbeHarness section 142 (13 checks,
harness 2095 total): the builder (53 bytes, read back),
the ChangeUserRights decode, the labels, the words, the
draft (toggle / differs / reseed / unnamed-bit refusal),
`withFriendRightsChanged` (given for a named friend, has
for the granter, stranger ignored, no-change returns the
same instance), the connect send (reliable, read back,
cold false, unknown-bits false and sends nothing), the
connect delivery (and the silent drop with no listener),
the list hit test (RIGHTS on the mirror rect, BACK first,
rows after), the editor hit test (three toggle rows, APPLY,
BACK, NAME / row-4 / gap null), the editor render (a
toggled bit and a differing draft both change pixels), and
the list render (RIGHTS teal, lit while armed).

## Still owed

- First run on a Quest.
- Adding friends from VR (needs the wire + the flat viewer's dialog shape) — landed as steps 80 and 104 (docs/M6-FRIEND-OFFER.md, docs/M6-FRIEND-ADD-BY-NAME.md).
- Friend request / offer flows naming the rights they ask for (the step-80 offer doc's later chunk) — landed as step 105 (docs/M6-FRIEND-OFFER-RIGHTS.md): the inbound detail carries a RIGHTS line, the armed status names the right beside the message, and both send confirmations read "REQUEST SENT - SEE ONLINE ON ACCEPT".
