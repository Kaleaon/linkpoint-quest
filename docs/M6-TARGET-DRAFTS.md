# M6 step 874 — remaining drafts judge their target, status flags die with their lines

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire.

## Survey

Step 873's candidate: the same transient family in the
remaining ownerless composers and status flags across
sub-view switches — pay/group-pay/notice drafts keyed to
their target; chat/IM/group/friend-list status error
flags blanked without their flag — for state judging
neither identity nor generation.

What already stood, now pinned:

- **Pay and group-pay drafts start empty on the latch**
  and clear on BACK/close, panel close, Exit VR and a
  fresh login (steps 49/59/107/108/113): a payment draft
  deliberately never stands across a close, unlike the
  conversation drafts, so it needs no stash — it needs
  to die on a change of target.
- **The notice draft stands across close and Exit VR**
  (step 61) and clears on send, group-leave and a fresh
  login, attachment with it (step 62).
- **Most status blankings already cleared their flag**;
  send paths on all four views set line and flag together.

The real set:

- **`openProfile` never disarmed the pay arm.** The
  PARTNER row opens the partner's profile in place
  (step 140): an amount and memo armed for one resident
  stood over the partner's profile, and the second PAY
  tap sent that gift to the partner.
- **A group leaving under its membership detail kept
  the group-pay arm.** The detail fell back to the list
  with the arm and drafts standing; opening another
  group's detail, PAY sent the left group's amount and
  memo to that group. The row open likewise never
  disarmed, so nothing at the switch judged the target.
- **The notice composer held one ownerless draft.**
  Subject, body and the picked attachment typed/picked
  for one group stood in the next group's composer
  (the draft stands across close by design) and SEND
  delivered them there.
- **18 status blankings left their error flag standing**
  across the chat (2), IM (8), group (6) and friend-list
  (2) views — fresh visits, BACKs, filter clears, Exit
  VR and fresh login blanked the line while the red
  flag waited for the next line to inherit it, step
  872/873's flag shape on the remaining views.

## Fix

- `openProfile` disarms the pay arm and clears amount
  and memo beside the notes arm it already cleared: a
  payment draft judges its peer by dying on the switch,
  never by standing armed over another resident.
- The membership detail's group-gone fallback and the
  membership row open both disarm group-pay and clear
  its drafts: no arm carries into a detail.
- `VrNoticeDrafts` (xr, pure): the standing subject/body
  drafts and picked attachment beside their group, other
  groups' drafts stashed by id, redacted `toString`.
  `openGroupNotices` keys it (and drops the preview
  filter on a switch — it belonged to the old draft);
  switching back restores subject, body, carets and
  attachment whole, so the deliberate stand-across-close
  survives per group. Send clears the standing draft as
  before; a left group drops its draft standing or
  stashed; a fresh login clears the whole state; Exit
  VR leaves it standing, as step 61 always did. The
  activity's draft/attachment fields are the model's
  standing half.
- Every chat/IM/group/friend-list status blanking now
  clears its error flag beside the line.

Deliberate stands: pay drafts never standing across a
close, notice drafts across close/Exit VR (now per
group), sent messages, the objects/radar status rules
of steps 115/873.

## Harness

Section 928, 10 checks: doc referenced, a notice draft
never crossing groups and restoring whole (attachment
included), reopen/blank/sent/cleared stash discipline,
redacted text, the notices open keying the draft and
login/leave clearing it, profile open disarming pay,
group-gone and row-open disarming group-pay, no status
blanking without its flag on the four views, the
deliberate stands pinned, and the latch/send clears
pinned.

## First Quest run

Arm PAY on one profile, type an amount and memo, tap
PARTNER: the partner's profile shows no armed payment;
PAY there starts an empty amount. Arm group PAY, leave
the group (or have it leave under the detail), open
another group: PAY starts empty. Type a notice for one
group with an attachment, BACK out, open another
group's notices and COMPOSE: empty composer, no
attachment; return to the first group: draft and
attachment stand. Provoke a red status on chat/IM/
group/friends, BACK out and reopen: no red line stands
over the fresh view.

## Landing

Remote 381eed39e60c91551bec4d8b6ccdbee7dc60e521,
tree ce531daefd5cde176a3784299543025015ef069c
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after the patch.
Harness section 928, 10 checks, 9795 total; whole
verify.sh section 928 all 10 PASS, harness +
Android compile passed (one unrelated GetMesh
timing check flaked on the first run under load,
clean on the retry), native 127 expected
(NDK gone). Local cbe3845b. UNVERIFIED-ON-DEVICE.
