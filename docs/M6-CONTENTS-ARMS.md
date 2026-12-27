# M6 step 885 — contents arms mirror their switches

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire.

## Survey

Step 884's candidate: the same transient family in
remaining root-view switches beyond these — contents view
status/filter arms across inspect/panel switches and
landings writing contents status over a switch — for state
judging neither identity nor generation.

What already stood, now pinned:

- **Every switch closes the contents whole.** Open and
  BACK-to-inspector, the panel close (Y and X ride it, Exit
  VR with them), opening another object's inspector, the
  inspector close, a region change and a fresh login each
  clear the view, object, page, status, filter, the
  destination picker with its filter, and all three arms
  with their picks/marks; the login clears the cache and
  the in-flight fetch mark too. A reopen starts at page 0
  with nothing lit.
- **The three arms are a radio** (COPY / MOVE / DELETE):
  latching one disarms the others whole, picks and marks
  with them, and the status names the latch; disarming
  drops its own pick/mark. Prev / Next keep the status, so
  a pending delete stays named while paging.
- **Sub-view excursions keep the naming line**: the
  destination picker carries its own status and clears it
  on BACK with arm and pick standing (a row tap reopens
  the picker and sends nothing); readers, texture /
  snapshot previews and the profile open only from an
  unarmed row and carry their own status, so no arm ever
  stands underneath them.
- **The fetch judges**: arrival and failure write the
  status only when they name the open object, the timeout
  tick rewrites only its own blank/loading narration (a
  confirmation over the re-ask stands), and an
  already-loading REFRESH writes nothing. The contents
  cache is full-id keyed and stands across a region change
  while the view closes.

The real set:

- **FILTER overwrote the delete confirm's naming line.**
  A marked row deletes on its second tap (TAP AGAIN TO
  DELETE), named only by the one status line. The FILTER
  tap replaced it (TYPE A NAME OR TYPE, the clear, then
  the DONE match count) while the pending mark stood, so
  the next row tap deleted unseen. The COPY / MOVE pick
  arms standing across a filter is by design — filtering
  to find the item is the point, and their next tap only
  picks.
- **REFRESH and its landings overwrote the same line.**
  Every REFRESH path rewrites the status (blank / OBJECT
  GONE / NOT CONNECTED / TRY AGAIN), the fetch arrival
  clears it and the failure replaces it — each judged by
  object, none by a standing confirm — while the mark
  stood through all of them.
- **A sound preview landing on the contents sink**
  (PLAYING / the failure line, judged by neither switch
  nor confirm — step 884 left this sink dropping nothing)
  replaced the naming line the same way, including after
  the view had closed and another object's contents had
  opened under it.
- **Closing the contents left its filter keyboards
  standing.** The panel close dropped every keyboard, but
  a region change, an inspector switch and the inspector
  close all close the contents through `closeTaskContents`
  with a contents- or destination-filter keyboard still
  up; its DONE then applied a query and wrote a match
  count over a view that was gone.

## Fix

- New `disarmTaskContentsDeleteConfirm()` (the pending
  mark only — the DELETE arm stands lit, the COPY / MOVE
  pick arms stand whole) runs where the naming line
  leaves: the FILTER tap, every REFRESH path past the
  already-loading return, the fetch arrival and failure
  landings on the open object, and a sound preview landing
  on the contents sink (the inventory sink keeps step
  884's disarm).
- `closeTaskContents` drops a keyboard standing on
  TASK_CONTENTS_FILTER or TASK_DESTINATION_FILTER with the
  view, so every close route — region, inspector switch,
  inspector close, panel — leaves no keyboard naming a
  gone list. Other fields' keyboards stand.

## Verify

Harness section 939 (10 checks, 9903 total): the doc is
referenced; the helper drops exactly the delete pending
mark; FILTER, REFRESH, both fetch landings and the sound
landings disarm; the close drops both filter keyboards;
and the stood pins above (switch closes, the radio and
picker BACK, fetch judging) hold. Whole verify.sh:
harness + Android compile pass, native 127 expected (NDK
gone).

Next: first Quest run (mark a delete, tap FILTER, DONE,
tap the row — it re-marks, nothing deletes; mark a
delete, tap REFRESH, let the list land, tap the row —
first tap again; play a sound, mark a delete before it
lands — PLAYING, next row tap re-marks; open the contents
filter keyboard and cross a region — keyboard gone).
Candidate: same transient family in remaining root-view
switches beyond these (inspect view status/arms across
contents/panel switches and landings writing inspect
status over a switch), for state judging neither identity
nor generation. Layer 2 still base-blocked.

## Landing

Remote 7862317169dec20b17cf1d7d7e79dd5e9e4bd786,
tree 319c9096c654b9d4eb58abbc4dc2317336de8886
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after the patch.
Harness section 939, 10 checks, 9903 total; whole
verify.sh section 939 all 10 PASS, harness +
Android compile passed (set -e reached native),
native 127 expected (NDK gone). Earlier runs:
section 939 9/10 (one harness marker span too
short, fixed), then a run killed by SIGTERM
mid-Android-compile with section 939 all 10 PASS;
final run clean, no FAIL.
Local e33163b4. UNVERIFIED-ON-DEVICE.
