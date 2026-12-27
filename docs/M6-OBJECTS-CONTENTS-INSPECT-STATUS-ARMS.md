# M6 step 896 — objects / contents / inspect confirms mirror their status lines

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire.

## Survey

Step 895's candidate: the same transient family in
remaining root-view switches beyond these — the objects /
contents / inspect sub-views' arms across their status
writers and landings, and any confirm named by a line
another surface's landing can write — for state judging
neither identity nor generation.

What already stood, now pinned:

- **The objects list and its Area Search carry no
  confirm.** FILTER, BACK, paging, a row tap (NO OBJECT
  ID or the inspector opens) and the search form /
  results writers name nothing a second tap would fire;
  open / BACK / fresh login / Exit VR clear the line
  with the view.
- **The inspect nine are a radio** (step 886) and the
  contents three are a radio (step 885): latching one
  disarms the rest, FILTER / HIDE / REFRESH / the pay
  send / the keyboard DONEs / the five notice landings
  disarm with the line, the contents fetch arrival /
  failure and a sound landing drop the delete mark, and
  every switch closes its view whole. Paging writes no
  status, so a standing confirm stays named.
- **Pick arms stand across refusals by design.** The
  contents COPY / MOVE picks and the destination
  picker's folder filter / send refusals keep arm and
  pick: the next tap only picks, or sends to the folder
  row the wearer taps under the picker's own title —
  nothing fires unnamed. A rename / description draft
  that fails validation reopens its keyboard, whose
  DONE re-names it.

The real set:

- **Refused inspect confirms kept their arm.** Every
  send refusal of the nine — BUY's validation refusal,
  OBJECT GONE and NOT CONNECTED across BUY / TAKE /
  TAKE COPY / DELETE / RETURN / DUPLICATE / DELINK, the
  rename / description drafts' OBJECT GONE and NOT
  CONNECTED, and the IN FLIGHT refusals — replaced the
  naming line (BUY L$ N — TAP AGAIN, DELETE — TAP
  AGAIN, APPLY RENAME TO …) while the arm or draft
  stayed lit, so the next tap fired — bought, deleted,
  returned, renamed — with nothing naming it. The
  refused-pending shape steps 892 and 895 dropped
  elsewhere; the handlers' own comments even promised
  the arm stayed for a retry.
- **The contents delete confirm did the same.** Its
  OBJECT GONE / NOT CONNECTED refusals kept the
  (DELETE?) mark under a line naming neither item nor
  confirm, so the next tap on the marked row deleted
  unnamed (ITEM GONE already dropped the mark).

## Fix

- `refuseInspectConfirm(text)` — disarms all nine
  confirms, then writes the refusal as an error — now
  carries every inspect send refusal above (26 sites).
  The next tap is a first tap again and re-names.
  Ownership refusals already disarmed; they ride the
  same helper now. The draft-validation refusal still
  reopens the keyboard and keeps its draft.
- The contents delete refusals drop the pending mark
  via `disarmTaskContentsDeleteConfirm()` before
  writing; the DELETE arm stands lit, so the next row
  tap re-marks (step 885's shape).

## Verify

Harness section 950 (10 checks, 10013 total): the doc is
referenced; the helper disarms before it writes; the
nine handlers' refusals route through it; the contents
delete refusals drop the mark; and the stood pins above
(objects / area no-confirm, both radios, landings,
picker picks) hold. Whole verify.sh: harness + Android
compile pass, native 127 expected (NDK gone).

Next: first Quest run (arm DELETE, go offline, tap
DELETE — NOT CONNECTED, DELETE unlit, reconnect, tap
DELETE — it re-names, nothing deletes; type a rename,
DONE, go offline, tap RENAME — NOT CONNECTED, next
RENAME tap opens the keyboard; mark a contents delete,
go offline, tap the row — NOT CONNECTED, mark gone,
next tap re-marks).
Candidate: same transient family in remaining root-view
switches beyond these (the media-controls / pay
sub-views' arms across their status writers and
landings, and any confirm named by a line another
surface's landing can write), for state judging neither
identity nor generation. Note onPanelClick is at the JVM
method limit — new inline click logic needs helper
extraction. Layer 2 still base-blocked.

## Landing

Landed Dec 27, 2026 as remote b5e74cc50caaa4735e872796fe9691de90357712 (tree 41a10b6ab96acfee42b37b11216d977725ab572f, verified local=remote). Whole verify.sh: run 1 section 950 all 10 PASS with one unrelated connect texture-fetcher timing FAIL; run 2 section 950 all 10 PASS, no FAIL, harness + Android compile passed, native 127 expected (NDK gone). UNVERIFIED-ON-DEVICE.
