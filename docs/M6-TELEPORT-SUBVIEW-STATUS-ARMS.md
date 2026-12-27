# M6 step 894 — teleport sub-view confirms mirror their status lines

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire.

## Survey

Step 893's candidate: the same transient family in
remaining root-view switches beyond these — the sit /
lure / request / history sub-views' arms across their
status writers and landings, and any confirm named by a
line another surface's landing can write — for state
judging neither identity nor generation.

What already stood, now pinned:

- **None of the four sub-views carries a confirm.** Sit
  toggles / object-sit / always-run send on the tap and
  record only after the send; lure ACCEPT / DECLINE and
  request YES / NO answer on the tap, mark only after
  the send, and dim once answered; a history row only
  refills the teleport form, and SAVE exports at once.
  Their filter queries are named by the lit FILTER
  button and the title counts, not only by the status
  line, so an answer or export line overwriting the
  filter count leaves the query named.
- **The search arms underneath stand across the
  excursion and re-show on BACK** — opening SIT / LURES /
  REQUESTS / HISTORY writes only the sub-view's own
  line, and the writers inside that take the teleport
  line (lure accept, history row, teleport landings)
  route through `setTeleportStatus`, which disarms them
  (step 893).
- **The sit refusal landing judges identity**: the
  connect answers only the pending object-sit target,
  and a ground-sit / stand clears that pending, so the
  refusal line is truthful whenever it lands; the
  walk-to-sit tick is the autopilot working as intended
  (step 878), its button reading STOP WALK.
- **Lure / request detail-gone fallbacks** clear id,
  status and message query (step 878); answers judge
  entry identity and answered state.

The real set:

- **The history SAVE landing judged generation and
  session, but not the visit.** Panel close bumped
  `historyExportGeneration` (step 883); BACK, a row-tap
  close and a fresh open did not, and BACK left
  `historyStatus` standing. SAVE, BACK, reopen, type a
  filter, DONE — the landing then wrote SAVED / EXPORT
  FAILED over the reopened picker's fresh line, the
  filter count included. A fresh login likewise left
  the old login's history status standing (its landing
  already judged the session; the line itself was the
  odd one beside lure / request).

## Fix

- History BACK and the row-tap close clear
  `historyStatus` and bump `historyExportGeneration`;
  a fresh open does both too, so a SAVE landing from
  the visit before drops whole — the file write
  stands, the panel-close rule (step 883) at the visit
  boundary. The three sites call one
  `clearHistoryVisit()` helper: inlining them pushed
  `onPanelClick` past the JVM 64 KB method limit
  (MethodTooLargeException on the first verify run;
  harness section 948 passed, Android compile failed).
- A fresh login clears the history status with the
  view, the lure / request rule.

## Verify

Harness section 948 (10 checks, 9993 total): the doc is
referenced; the export landing judges generation +
session; BACK / row / fresh open bump the generation
(and BACK / row clear the line); fresh login clears
the line; and the stood pins above (no-confirm views,
search-arm excursion, sit identity, lure / request
answers, lit FILTER) hold. Whole verify.sh: harness +
Android compile pass, native 127 expected (NDK gone).

Next: first Quest run (SAVE in HISTORY, BACK, reopen,
filter, DONE — the count line stands, no SAVED lands
over it; arm PLACES, DONE, open SIT, BACK — PLACES
still lit under its naming line; arm PLACES, DONE,
accept a lure — PLACES unlit on return).
Candidate: same transient family in remaining root-view
switches beyond these (the covenant / parcel-access
sub-views' arms across their status writers and
landings, and any confirm named by a line another
surface's landing can write), for state judging neither
identity nor generation. Layer 2 still base-blocked.

## Landing

Remote 11790b877e0f648fff43e12a934a1e7b9b1321c3,
tree 36dcd115f611644b1cf6b021deecd79272d61e10
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after the patch.
Harness section 948, 10 checks, 9993 total; whole
verify.sh run 1 section 948 all 10 PASS, no FAIL,
Android compile failed MethodTooLargeException on
onPanelClick (fixed by the clearHistoryVisit helper);
run 2 section 948 all 10 PASS, no FAIL, harness +
Android compile passed (set -e reached native),
native 127 expected (NDK gone).
Local 12e927cf. UNVERIFIED-ON-DEVICE.
