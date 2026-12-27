# M6 step 884 — inventory arms mirror their switches

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire.

## Survey

Step 883's candidate: the same transient family in
remaining root-view switches beyond these — inventory view
status/filter arms across chat/radar switches and landings
writing inventory status over a switch — for state judging
neither identity nor generation.

What already stood, now pinned:

- **The panel close closes the inventory whole** — view,
  folder, filter, page, status, point picker, mute list,
  notecard / script / texture / snapshot sub-views, all
  seven arms with their drafts, and the trash-purge arm
  (step 877's panel-drafts set). Y and X both ride it, Exit
  VR rides it, and a fresh login clears the same set to
  EMPTY. A reopen starts at the root with nothing lit.
- **The seven row arms are a radio** (DELETE / MOVE / COPY
  / LINK / GIVE / RENAME / NEW FOLDER, EMPTY TRASH an
  eighth in the trash): latching one disarms the others
  whole, drafts and pickers with them, and the status names
  the latch. Any other inventory tap disarms the purge arm.
- **Folder navigation and BACK clear the pending marks**
  and the rename / new-folder drafts in the opener itself;
  the arms stay latched with their buttons lit, so the next
  row tap is a first tap again and a RENAME / NEW FOLDER
  tap re-opens the keyboard. Leaving the view at the root
  disarms outright. Prev / Next keep the status, so a
  pending delete stays named while paging.
- **Sub-view excursions keep the naming line**: MUTED, the
  move / copy / link / give pickers, and the readers each
  carry their own status and clear it on BACK, so the
  inventory line naming a standing arm is still there on
  return. A picker BACK keeps its pick; the row tap
  reopens the picker and sends nothing.
- **The folder fetch judges**: generation and the open
  folder for its COULD NOT LOAD, the timeout tick rewriting
  only its own blank/loading narration (a confirmation over
  the fetch stands), the refetch silent on failure. The
  inventory, its folder, filter and arms are the account's
  and stand across a region change.

The real set:

- **FILTER overwrote the button-confirm arms' naming
  line.** RENAME and NEW FOLDER apply on a second tap of
  their own button (APPLY RENAME TO / CREATE FOLDER), and
  a pending DELETE confirms on its row's second tap (TAP
  AGAIN TO DELETE) — each named only by the one status
  line. The FILTER tap replaced it (TYPE A NAME OR TYPE,
  the clear, then the DONE match count) while arm, draft
  and pending mark stood, so the next RENAME / NEW FOLDER
  tap applied unseen. The pick arms standing across a
  filter is by design — filtering to find the item is the
  point, and their next tap only picks.
- **Two landings overwrote the same line.** A folder
  fetch failure (COULD NOT LOAD, judged by folder and
  generation but not by a standing confirm) and a sound
  preview landing on the inventory line (PLAYING / the
  failure line, judged by neither) each replaced the
  naming line while the confirm stood.
- **The point picker's BACK left its line standing.** Its
  FILTER writes on the shared inventory status (TYPE POINT
  OR (HUD), the clear, the DONE count) and BACK cleared
  none of it, so a point-filter line stood over the
  inventory list — the one picker whose BACK did not clear
  its own status.
- **A region change left the give-recipient picker
  standing** over the old region's nearby residents (rows
  read live from presence, which the scene only empties on
  its next snapshot switch), filter and keyboard with it.
  The picked item is the account's; the recipient list is
  the region's.

## Fix

- New `disarmInventoryButtonConfirms()` (RENAME and NEW
  FOLDER whole with drafts, the purge arm, and DELETE's
  pending mark — the pick arms and an unpending DELETE
  stand) runs where the naming line leaves: the FILTER
  tap, the folder-fetch failure landing, and a sound
  preview landing on the inventory sink (the contents
  sink is another view's line and drops nothing).
- The point picker's BACK clears the shared inventory
  status with the picker, the other pickers' BACK rule.
  A wear still overwrites it with WEARING.
- `clearRegionTransientState` closes the give-recipient
  picker (filter, page, status, and a keyboard standing on
  its filter). The GIVE arm and its pick stand; a row tap
  reopens the picker on this region's residents.

## Verify

Harness section 938 (10 checks, 9893 total): the doc is
referenced; the helper drops exactly the button confirms;
FILTER, the fetch failure and the sound landings disarm;
the point-picker BACK clears the line; the region change
closes the give picker; and the stood pins above (panel
close / fresh login sets, the radio, navigation clearing
pending, sub-view BACKs, fetch judging) hold. Whole
verify.sh: harness + Android compile pass, native 127
expected (NDK gone).

Next: first Quest run (type a rename, DONE, tap FILTER,
DONE, tap RENAME — it re-latches, nothing renames; arm a
delete pending, let a folder fetch fail — COULD NOT LOAD,
next row tap is a first tap; filter the point picker,
BACK — blank status; cross a region with the give picker
open — picker closed, GIVE still lit).
Candidate: same transient family in remaining root-view
switches beyond these (contents view status/filter arms
across inspect/panel switches and landings writing
contents status over a switch), for state judging neither
identity nor generation. Layer 2 still base-blocked.

## Landing

Remote d72597457a02ba0a2396dae4df0338c615511645,
tree f5e6c9089d65e8cb30af32f4e7fc779d8cce40b4
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after the patch.
Harness section 938, 10 checks, 9893 total; whole
verify.sh section 938 all 10 PASS, harness +
Android compile passed (set -e reached native),
native 127 expected (NDK gone). Earlier run:
section 938 9/10 plus one radar-arms FAIL, both
harness marker spans too short after the new
blocks landed (fixed); final run clean, no FAIL.
Local e4af2c76. UNVERIFIED-ON-DEVICE.
