# M6 step 890 — friend-list confirms mirror their status line

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire.

## Survey

Step 889's candidate: the same transient family in
remaining root-view switches beyond these — offer/friend
detail status and arms across panel switches and landings
writing offer status over a switch — for state judging
neither identity nor generation. The offer and
friend-request details carry no confirm: ACCEPT / DECLINE
are one-tap, answered synchronously in the detail, the
buttons dimming on the answered mark, and every status
writer there is in-view (FILTER, paging, BACK, row open,
the answer itself). The friend arms live on the friends
list, four confirms named only by the one friend-list
status line: REMOVE (its pending mark, TAP AGAIN TO
REMOVE <name>), RIGHTS (TAP A FRIEND FOR RIGHTS), ADD and
SEARCH (arm + typed draft, SEARCH <name> after DONE).
Only REMOVE and RIGHTS were a radio.

What already stood, now pinned:

- **Every switch clears the confirms.** List BACK (the
  pending mark, RIGHTS, the ADD and SEARCH flows), a row
  opening a thread, panel close and a fresh login each
  leave no confirm able to fire unnamed; the REMOVE arm
  itself may stay latched across BACK, but with no
  pending mark the next row tap only re-names.
- **Paging and excursions keep their own line.** Prev /
  Next write no status. The people-search results and
  the rights editor carry their own status; the
  terminated-friendship listener drops a pending mark
  naming the gone friend, and the removed/answered
  notices ride the flat line, never the list's.

The real set:

- **The four confirms were not a radio.** Latching ADD
  or SEARCH overwrote the naming line while a REMOVE
  pending mark or the RIGHTS arm stood lit, and latching
  REMOVE or RIGHTS overwrote it while an ADD / SEARCH
  draft stood — the next tap (a row, ADD, SEARCH) fired
  unseen.
- **FILTER overwrote the naming line** — TYPE A NAME OR
  STATE on the tap, the blank clear, and the DONE match
  count — while every confirm stood.
- **The keyboard DONEs overwrote it.** ADD's DONE and
  SEARCH's DONE named their own draft over a standing
  REMOVE / RIGHTS naming.
- **The friend-add landings overwrote it** — the reply's
  NO MATCH / NO PERSON ID, the offer outcomes
  (ALREADY FRIENDS / NOT CONNECTED / REQUEST SENT), and
  the fifteen-second NO ANSWER timeout — including over
  a confirm armed while the search was in flight.
- **A refused or landed removal overwrote it.**
  `removeFriend`'s NOT A FRIEND / NOT CONNECTED kept the
  pending mark latched under a line that no longer named
  it; REMOVED left standing drafts unnamed.
- **The rights excursion left it stale.** Opening the
  editor disarmed RIGHTS but left its naming line (and
  any ADD / SEARCH draft unnamed under it) for BACK to
  re-show; RIGHTS SENT overwrote the line the same way.

## Fix

- New `disarmFriendListArms(keep)` drops the REMOVE
  pending mark (the arm staying latched, so the next row
  tap re-names it — the group-leave rule, step 889), the
  RIGHTS arm, and the ADD / SEARCH arms with their
  drafts, sparing the one named. In-flight searches and
  the people-search results are not arms and stand.
- Each latch and each send runs it keeping its own (the
  four are a radio; a refusal keeping its own lit still
  disarms the rest); it runs whole on the FILTER tap and
  its DONE, on a removal's every outcome, on the rights
  editor open and its RIGHTS SENT; the ADD / SEARCH
  DONEs keep their own; the friend-add landings spare
  the draft whose keyboard is up, its DONE re-naming it
  (`friendListArmKeyboardKeep`, the membership rule).

## Verify

Harness section 944 (10 checks, 9953 total): the doc is
referenced; the helper drops the four sparing the named
one; the four latches radio; FILTER and its DONE, the
ADD / SEARCH DONEs, the sends, the landings sparing a
keyboard draft, and the removal / rights writes disarm;
and the stood pins above (switch clears, paging, the
terminated-friendship mark drop, offer / request details
one-tap) hold. Whole verify.sh: harness + Android
compile pass, native 127 expected (NDK gone).

Next: first Quest run (arm REMOVE on a friend, tap ADD,
DONE, tap the friend's row — it re-names, nothing
removes; type an ADD name, DONE, tap REMOVE, tap ADD —
keyboard fresh, nothing searches; arm RIGHTS, tap
FILTER, DONE, tap a row — thread opens, no editor; arm
REMOVE offline, tap the row again — NOT CONNECTED, tap
again — it re-names; arm REMOVE while an ADD search is
in flight, let NO ANSWER land — row tap re-names).
Candidate: same transient family in remaining root-view
switches beyond these (offer/friend-request export
landings writing SAVED over a detail switch — their
step-855 guard judges generation and owner, never the
open detail, unlike the group export's session judge;
and the chat-invite list ACCEPT arm across its status
writers), for state judging neither identity nor
generation. Layer 2 still base-blocked.

## Landing

Remote eaaf432566389fb4777e4eac3d407159ad4e5f36,
tree e6fed4db0ca0a738bba27a557837a0a3b7af3800
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after the patch.
Harness section 944, 10 checks, 9953 total; whole
verify.sh single run section 944 all 10 PASS, no
FAIL, harness + Android compile passed (set -e
reached native), native 127 expected (NDK gone).
Local 342a3aea. UNVERIFIED-ON-DEVICE.
