# M6 step 889 — group LEAVE confirm mirrors its status line

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire.

## Survey

Step 888's candidate: the same transient family in
remaining root-view switches beyond these — group
session/list status and arms across panel switches and
landings writing group status over a switch — for state
judging neither identity nor generation. The group view
has one confirm: LEAVE on the open session, named only
by the one group status line (TAP LEAVE AGAIN TO LEAVE
...), its button reading LEAVE? while pending. The list
carries no confirm — DISMISS and the chat-invite taps
are one-tap — so list writers (FILTER and its DONE,
CHAT INV / DISMISS, the invite-accept landing, which
writes only while no session is open) cannot strand it.

What already stood, now pinned:

- **Every switch clears the pending mark.** Session
  BACK, list BACK (the arm outright), opening the list
  from chat, the session-gone fallback in the pixels
  provider and in `closeGroupSessionIfGone`, a mute
  that lands, the seeded-mute close, panel close and a
  fresh login each leave no confirm able to fire
  unnamed; a row opening a session therefore never
  inherits one.
- **Paging, composer and excursion keep the naming
  line.** Scrollback Prev / Next and list Prev / Next
  write no status. The composer keyboard and its DONE
  write no group status. A log-line tap opens the
  speaker's profile over the session with its own
  status; BACK re-shows the naming line as left.
- **The landings judge identity.** The chat-session
  start / rejoin / force-close lines write only on
  their own session or the list, never another
  session's view; the export landing judges generation,
  owner and open session; a force-close of the open
  session clears the mark with the session itself.

The real set:

- **FILTER overwrote the naming line** — TYPE TEXT on
  the tap, the blank clear, and the DONE match count —
  while the pending mark stood, so the next LEAVE tap
  left the group with its naming line gone.
- **SEND, MUTE's refusal and SAVE overwrote it** —
  NOTHING TO SEND / NOT CONNECTED / the blank success,
  ALREADY MUTED, NOTHING TO SAVE / EXPORT FAILED, and
  the export's SAVED / EXPORT FAILED landing, which
  could also land over a LEAVE re-armed while the
  write was in flight.
- **A refused leave send overwrote it.** `leaveGroup`'s
  NOT CONNECTED kept the pending mark latched under a
  line that no longer named it — in the session view,
  and in the membership detail's copy of the same line
  (step 888's radio never saw the confirm's own
  refusal).
- **The session landings overwrote it** — start reply,
  rejoin and force-close, judged by session, never by
  a standing confirm.

## Fix

- New `disarmGroupLeaveConfirm()` drops the pending
  mark, the arm staying latched so the next LEAVE tap
  re-names it (FirstTap) instead of confirming. It
  runs where the naming line leaves without a latch:
  the session FILTER tap and its DONE, SEND, MUTE's
  already-muted refusal, SAVE and its landing, the
  refused leave send, and the three session landings
  inside their identity guards.

## Verify

Harness section 943 (10 checks, 9943 total): the doc is
referenced; the helper drops the pending mark only;
FILTER and its DONE, SEND / MUTE / SAVE, the export
landing and the refused leave, and the three landings
disarm; and the stood pins above (switch clears,
paging / composer / profile excursion, list writers,
landing identity) hold. Whole verify.sh: harness +
Android compile pass, native 127 expected (NDK gone).

Next: first Quest run (arm LEAVE, tap FILTER, DONE,
tap LEAVE — it re-names, nothing leaves; arm LEAVE,
SEND a line, tap LEAVE — first tap again; arm LEAVE,
SAVE, let SAVED land, tap LEAVE — first tap; arm
LEAVE offline, tap LEAVE — NOT CONNECTED, tap LEAVE
again — it re-names; arm LEAVE, let a rejoin land —
LEAVE unlit).
Candidate: same transient family in remaining root-view
switches beyond these (offer/friend detail status and
arms across panel switches and landings writing offer
status over a switch), for state judging neither
identity nor generation. Layer 2 still base-blocked.

## Landing

Remote 07651bb777b7f1aa456dfb983d5c2a71d2753a4e,
tree 44bafd2a2e906250404664df1b25bce79d8ca035
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after the patch.
Harness section 943, 10 checks, 9943 total; whole
verify.sh run 1 section 943 9/10 (one harness marker
span too short, fixed); run 2 section 943 all 10
PASS with one unrelated kick mid-handshake timing
FAIL (passed runs 1 and 3); run 3 section 943 all
10 PASS, no FAIL, harness + Android compile passed
(set -e reached native), native 127 expected
(NDK gone).
Local 6de1ad42. UNVERIFIED-ON-DEVICE.
