# M6 step 883 — teleport arms mirror their switches

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire.

## Survey

Step 882's candidate: the same transient family in
remaining root-view switches beyond these — teleport view
status/form arms across chat/radar switches and landings
writing teleport status over a switch — for state judging
neither identity nor generation.

What already stood, now pinned:

- **The form and status stand across a panel close by
  rule**: the form is unsent text (the region re-prefills
  on the fresh open), the status feeds the flat line, and
  the fresh teleport open clears it so a stale result never
  reads as this visit's. Fresh login and Exit VR clear
  form, status, picker, history and sit whole.
- **Every sub-view's fresh open clears its own set**
  (landmarks / history / sit / lures / requests: status,
  page, filter), and BACK clears the landmark create arm,
  the filters and the pages. A landmark row tap disarms
  the create arm before it teleports; page PREV / NEXT keep
  the status naming a standing arm.
- **The async landings judge**: the form lookup judges its
  generation and the very connect it sent on (step 853), so
  a region change or fresh login drops it whole; the
  landmark folder fetch judges its generation (step 847)
  and writes COULD NOT LOAD only while the picker stands;
  the history export judges generation + session (step
  855); place / event / classified replies find no pending
  search after a close and drop by query id, and their
  teleport asks die with the view. Teleport progress /
  arrival / failure route through `setTeleportStatus` to
  the view standing open, else the flat line.
- **Region change**: the sit pose/status clear (step 870)
  while the sit view stands — its controls are this
  place's too; the history, the directory searches and the
  destination form are the account's / grid's, not the old
  region's, and stand.

The real set:

- **The panel close left the history picker standing** —
  the one teleport sub-view `closeChatPanel` never closed.
  Y (close, then reopen chat) or X (radar) claimed to open
  chat / radar while the history pixels and clicks, which
  outrank both, stood over them; BACK from there landed on
  a teleport view already closed. Its SAVE landing also
  judged neither close, writing SAVED / FAILED over a
  reopened picker.
- **The form's three search arms co-stood.** PLACES,
  EVENTS and CLASSIFIEDS each latch an arm + draft the
  second tap fires, and the one status line names only the
  latest latch (the keyboard DONE lines name theirs) — so
  latching EVENTS after PLACES left the places draft lit
  unseen, and the next PLACES tap fired it. A TELEPORT /
  HOME send likewise overwrote the naming line while an
  arm stood.
- **The landmark FILTER tap overwrote the create arm's
  naming status** (TYPE THE LANDMARK NAME, or the clear),
  arm and draft standing: the next NEW LANDMARK tap applied
  the name with no confirmation on screen.
- **A region change left the landmark create arm standing**
  naming the old region (the draft defaults to that name):
  a NEW LANDMARK tap in the new region would create this
  place's landmark under the old region's name, and a
  keyboard standing on the create field DONE'd into it.

## Fix

- `closeChatPanel` closes the history picker (page and
  status with it; the filter already went) and bumps
  `historyExportGeneration`, so a SAVE landing after the
  close drops its line — the file write stands, the chat
  export's rule (step 881).
- New `disarmTeleportSearchArms()` (all three arms and
  drafts whole) runs where the naming line leaves:
  latching any of PLACES / EVENTS / CLASSIFIEDS, and the
  TELEPORT / HOME sends.
- The landmark FILTER tap disarms the create arm and
  clears its draft.
- `clearRegionTransientState` disarms the landmark create
  arm, clears its draft, and drops a keyboard standing on
  the create field. The picker, its list and filter stand.

## Verify

Harness section 937 (10 checks, 9883 total): the doc is
referenced; the panel close closes history and bumps the
export generation; latching and both sends disarm; the
helper clears all three arms; FILTER and the region
change disarm the create arm; and the stood pins above
(form/status stands, landing judging, fresh-open/BACK
sets) hold. Whole verify.sh: harness + Android compile
pass, native 127 expected (NDK gone).

Next: first Quest run (open HISTORY, Y, Y — chat shows,
not the picker; arm PLACES, DONE, arm EVENTS, DONE, tap
PLACES — it re-latches, nothing searches; arm NEW
LANDMARK, tap FILTER, tap NEW LANDMARK — keyboard, no
create; cross a region with the create arm lit — arm
gone).
Candidate: same transient family in remaining root-view
switches beyond these (inventory view status/filter arms
across chat/radar switches and landings writing inventory
status over a switch), for state judging neither identity
nor generation. Layer 2 still base-blocked.

## Landing

Remote be4233e191b364344ee4720efc90e0ab0ff4d943,
tree 6fc6fee45c20518e48814e81aab7b88a5554d10f
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after the patch.
Harness section 937, 10 checks, 9883 total; whole
verify.sh section 937 all 10 PASS, harness +
Android compile passed (set -e reached native),
native 127 expected (NDK gone). Earlier runs: one
killed by a service restart mid-compile; one
section 937 8/10, two harness marker bugs (fixed)
+ one unrelated connect timing FAIL; final run
clean, no FAIL.
Local 878872d5. UNVERIFIED-ON-DEVICE.
