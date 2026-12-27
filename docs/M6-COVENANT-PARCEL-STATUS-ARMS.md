# M6 step 895 — covenant / parcel-access confirms mirror their status lines

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire.

## Survey

Step 894's candidate: the same transient family in
remaining root-view switches beyond these — the covenant /
parcel-access sub-views' arms across their status writers
and landings, and any confirm named by a line another
surface's landing can write — for state judging neither
identity nor generation.

What already stood, now pinned:

- **The covenant view carries no confirm.** REFRESH
  re-asks (inert while an ask is out), BACK returns; its
  landing and timeout rewrite only the loading narration
  (`recordStatusAfterLanding` / `recordStatusAfterTimeout`),
  and open / BACK / panel close / fresh login / region
  change clear the line with the view.
- **The three parcel arms are already a radio** (step
  878): a row arm, RETURN and ADD each disarm the other
  two and name themselves on the one status line; REFRESH,
  BACK, open, panel close, fresh login and region change
  disarm with the line. Row / ADD taps are inert while a
  list ask is out, ADD while its search is out, so the
  naming line stands untouched; the list landing and the
  ask timeout rewrite only the loading narration, so a
  RETURN arm latched during a refresh keeps its line.
- **The add search's landings judge identity**: the reply
  stash is cleared by every arm latch (the radio clears
  the search whole), so a no-match / NO ANSWER landing
  only ever overwrites its own SEARCHING line, and a match
  re-judges parcel and region before adding. A blank-draft
  refusal stays armed and sends nothing.

The real set:

- **Paging disarmed but left the arm line standing.**
  PREV / NEXT dropped the removal / RETURN / ADD arms
  (step 878) without touching the status, so "TAP AGAIN
  TO REMOVE …", the RETURN arm line, an "ADD … TO …?"
  draft line or a dead SEARCHING line stood over arms
  that no longer existed — the mirror of the family
  defect, a line naming a confirm nothing would fire.
- **RETURN's refusal overwrote the naming line.** With
  no parcel named yet, ADD can still latch (it guards
  only loading / search), type a name and stand named;
  a RETURN tap then refused NO PARCEL YET over that line
  while the add arm stayed lit, so the next ADD tap sent
  the people search unnamed.
- **The add search's NOT CONNECTED kept the arm.** The
  second ADD tap's refusal replaced "ADD … TO …?" while
  arm and draft stood lit, so the next ADD tap searched
  (and could add) under a line naming neither name nor
  list — the refused-pending shape step 892 dropped
  elsewhere.

## Fix

- `disarmParcelAccessArms()` — all three arms plus the
  status line — called by PREV / NEXT (the line goes with
  the arms; paging past either end stays inert, arm and
  line standing together) and by RETURN's refusal before
  it writes. The helper also shrinks `onPanelClick`,
  which sits at the JVM 64 KB method limit (step 894).
- The add search's NOT CONNECTED drops arm and draft via
  `clearParcelAccessAdd()` before writing, so the next
  ADD tap reopens the keyboard fresh.

## Verify

Harness section 949 (10 checks, 10003 total): the doc is
referenced; the helper disarms whole; PREV / NEXT /
RETURN-refusal route through it; the refused search drops
its arm; and the stood pins above (covenant no-confirm,
the radio, narration-only landings, visit clears) hold.
Whole verify.sh: harness + Android compile pass, native
127 expected (NDK gone).

Next: first Quest run (arm a removal, NEXT — the line
clears with the arm; type an add name with no parcel
named, DONE, tap RETURN — NO PARCEL YET, ADD unlit, next
ADD tap opens the keyboard; arm ADD, DONE, go offline,
tap ADD — NOT CONNECTED, ADD unlit, reconnect, tap ADD —
keyboard fresh, nothing searches).
Candidate: same transient family in remaining root-view
switches beyond these (the objects / contents / inspect
sub-views' arms across their status writers and landings,
and any confirm named by a line another surface's
landing can write), for state judging neither identity
nor generation. Note onPanelClick is at the JVM method
limit — new inline click logic needs helper extraction.
Layer 2 still base-blocked.

## Landing

Remote 73858b7baca7d63a2fa7550a4af8aa5a10f1a0f9,
tree e31ae6f95cac22222a955aa0c8bd4f04d553a5a2
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after the patch.
Harness section 949, 10 checks, 10003 total; whole
verify.sh run 1 section 949 9/10 plus one stale
paging pin (both fixed); run 2 section 949 all 10
PASS, no FAIL, harness + Android compile passed
(set -e reached native), native 127 expected
(NDK gone).
Local 9435c5d3. UNVERIFIED-ON-DEVICE.
