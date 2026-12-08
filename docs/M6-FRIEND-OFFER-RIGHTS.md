# M6, step 105 — the friend request / offer flows naming the rights they ask for (Dec 8, 2026)

Landed Dec 8, 2026 (remote `d39cc34506cea17bd8d7308b1287200a34525a95`). Still UNVERIFIED-ON-DEVICE: nothing here has
run on a Quest.

The friend request / offer flows never said what a friendship
asks for. The wearer could send an offer (steps 80/104) and
answer one (steps 10/11) without ever seeing the right the
friendship starts with — and the rights editor (step 88) and
the friends-list rights line (step 103) both showed rights
only once the friendship already existed. This step closes
the gap: both flows now name the rights they ask for, before
the decision lands.

## The fact, verified first

A dialog-38 friendship offer carries no rights payload on
the wire — the flat viewer's `ViewerSession.sendFriendRequest`
sends only the message (dialog 38, a fresh random IM session
id), and the inbound offer the grid sends carries only the
session id, the sender, and the text. What the offer asks
for is the grid's creation rule, read off the base before any
code was written (`ViewerSession.onInstantMessage`, dialog 39):

> A fresh friendship starts with see-online granted both
> ways and the friend online (LibreMetaverse's accept arm;
> OpenSim stores CanSeeOnline both ways at creation).

The base records the accept with `rightsGiven =
rightsHas = FriendRights.SEE_ONLINE`, and this shell's
`VrFriends.withAcceptedFriend` records the same pair (step
80, harness section 134). So the one right a fresh
friendship starts with is SEE ONLINE (bit 1) — and the
naming in this step is the UI surfacing that rule, never a
wire change. Changing the set after the friendship exists
stays the rights editor's job (step 88, GrantUserRights).

## What landed

- The pure-Kotlin offer-rights model
  (`app/linkpoint/quest/xr/VrFriendshipOffer.kt`):
  `FRESH_FRIENDSHIP_RIGHTS` (`FRIEND_RIGHT_SEE_ONLINE`,
  bit 1 — the only right a fresh friendship starts with) +
  `freshFriendshipRightsWords` ("SEE ONLINE", the step-88
  `friendRightsWords` for the set) + `friendOfferRightsLine`
  ("RIGHTS: SEE ONLINE") + `friendRequestSentLine`
  ("REQUEST SENT - SEE ONLINE ON ACCEPT") +
  `friendRequestArmedLine` ("REQUEST: <message> - SEE ONLINE
  ON ACCEPT"). The hyphen is the panel font's "-" — the 5×7
  font has no em-dash (anything else maps to a space), so
  the lines are written with the glyph the panel can draw.
- The inbound offer detail (`VrFriendPanel.kt`): a fourth
  detail line, RIGHTS, under FROM / MESSAGE / STATUS — the
  detail area (y 48..300, nine rows at 28 px pitch) held
  three lines and takes the fourth with no layout change,
  no hit-test change (details are never hits). The line
  stands while the offer is answered: an accepted offer's
  rights ARE this set (the grid granted them at creation),
  a declined offer's would have been.
- The outbound offer arms (`QuestVrActivity.kt`): the
  profile arm's keyboard DONE status now names the message
  AND the right (`friendRequestArmedLine`), so the wearer
  sees both before the second tap sends the offer; both
  send confirmations — the profile arm's and the by-name
  flow's (step 104) — now read `friendRequestSentLine`
  ("REQUEST SENT - SEE ONLINE ON ACCEPT") instead of the
  bare "REQUEST SENT". The by-name flow's armed status
  stays "SEARCH <name>": that status names the name to
  search for, not the offer, and the offer's rights are
  named on its send confirmation like the profile arm's.

## What is NOT here

- No wire change: the dialog-38 offer is byte-identical to
  step 80's (the same `FriendRequestSend.toOutgoing`), and
  the AcceptFriendship / DeclineFriendship answers are
  step 10's. The rights are named, never sent.
- No rights choice at offer time: the offer cannot ask for
  SEE ON MAP or MODIFY OBJECTS — the grid grants SEE ONLINE
  at creation and nothing else, and the wearer changes the
  set from the rights editor after the friendship exists.
  A picker for the opening set would be inventing a wire
  the grid does not have.
- The friends list itself is unchanged: its rows already
  name each friend's granted rights (step 103), and the
  offer list's rows stay the sender + message + answer
  state — the detail is where an offer's rights belong.

## Verification

ProbeHarness section 159 (12 checks, harness 2271 total):
the fresh set (exactly SEE ONLINE, bit 1), the words, the
three lines (detail, sent, armed — the armed line with a
typed message and with the resolved default), the tie to
the recorded truth (a fresh accept carries exactly
`FRESH_FRIENDSHIP_RIGHTS` both ways), the detail render
drawing the RIGHTS line on the fourth row while pending
and while answered, the hyphen rule (no em-dash in either
line — the panel font cannot draw it), the armed line
keeping its suffix on a max-length message, and the sent
line keeping the old "REQUEST SENT" up front. The
section-65 detail render checks still pass — they count
bright text across the whole detail area, and the fourth
line only adds to it. The Android compile + NDK compile +
host probes + M2 verify ride `verify.sh`, as usual. First
run on a Quest is still owed.
