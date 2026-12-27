# M6 step 898 — inventory / radar / chat confirms mirror their status lines

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire.

## Survey

Step 897's candidate: the same transient family in
remaining root-view switches beyond these — the
inventory / radar / chat sub-views' arms across their
status writers and landings, and any confirm named by a
line another surface's landing can write — for state
judging neither identity nor generation.

What already stood, now pinned:

- **The inventory arms are a radio and switches disarm.**
  DELETE / MOVE / COPY / LINK / GIVE / RENAME / NEW
  FOLDER / EMPTY TRASH latch one at a time; FILTER, the
  teleport landing and the other line writers drop the
  button confirms whole, sparing a standing keyboard
  draft whose DONE re-names it (steps 884 / 893). EMPTY
  TRASH drops its arm on every second-tap outcome. The
  picker arms (MOVE / COPY / LINK / GIVE) keep their
  pick across a refused destination send by design —
  the picker stays open under its MOVE TO / COPY TO /
  LINK TO / GIVE TO title and the next tap sends to the
  tapped destination row, the contents rule (step 896);
  their row refusals likewise only refuse a pick.
- **The radar arms disarm on every switch.** RANGE,
  FILTER, a row open, BACK / panel close / Exit VR /
  fresh login drop the offer and request arms whole
  (step 882), and latching one disarms the other.
- **Chat carries no confirm.** The composer draft stands
  visible in the view, SEND acts on the tap, and the
  chat-invite ACCEPT already drops its arm on every
  refusal and landing (steps 879 / 891).

The real set:

- **Every refused inventory button confirm kept its
  arm.** The delete pending mark (item and folder
  NOT CONNECTED, folder validation), the rename arm and
  draft (validation and NOT CONNECTED, item and folder,
  send and keyboard-DONE alike, gone-target included),
  the new-folder arm and draft (validation, NO
  INVENTORY, NOT CONNECTED, DONE refusal), and a
  protected-folder row refusal over a standing pending
  mark or rename draft all replaced the naming line
  (TAP AGAIN TO DELETE …, APPLY RENAME TO …, CREATE
  FOLDER …) while the confirm stayed lit. Once the
  connection or the folder state moved, the next row or
  button tap fired under a line naming neither target
  nor draft — the refused-confirm shape steps 895–897
  dropped on the parcel, inspect, contents and pay
  surfaces.
- **The radar offer and request refusals kept their
  arms.** A NOT CONNECTED (or CANNOT … YOURSELF) send
  replaced the line naming the resident and message
  while arm, target and draft stayed lit, so the next
  OFFER / REQUEST tap on the row sent unnamed once the
  connection returned.

## Fix

- `refuseInventoryConfirm(text)` — drops the button
  confirms whole (`disarmInventoryButtonConfirms`)
  before writing the refusal. All eighteen refusal
  sites route through it: the delete, rename and
  create send refusals, the RENAME / NEW FOLDER
  keyboard-DONE refusals, the rename button's
  gone-target refusals, and the delete / rename row
  refusals.
- `refuseRadarOffer(text)` / `refuseRadarRequest(text)`
  — each drops its arm, target and draft whole before
  writing the refusal, so the next tap re-latches and
  re-names. The helpers also shrink the click / DONE
  handlers, which sit at the JVM method limit (step
  894).

## Verify

Harness section 952 (10 checks, 10033 total): the doc is
referenced; the helpers disarm before writing; the
inventory send, DONE and row refusals and the radar
send refusals route through them; and the stood pins
above (picker picks kept, radar switch disarms, chat
no-confirm and invite refusal) hold.
Whole verify.sh: harness + Android compile pass, native
127 expected (NDK gone).

Next: first Quest run (mark a delete, go offline, tap
the row — NOT CONNECTED, mark gone, reconnect, tap the
row — it re-marks and re-names, nothing deletes; type
a rename, DONE, go offline, tap RENAME — NOT
CONNECTED, RENAME unlit, next tap re-latches; arm a
radar OFFER, DONE, go offline, tap OFFER — NOT
CONNECTED, OFFER unlit, reconnect, tap OFFER —
keyboard fresh, nothing sends).
Candidate: same transient family in remaining root-view
switches beyond these (the profile lure / friend-offer
and landmark-create refused confirms, and any confirm
named by a line another surface's landing can write),
for state judging neither identity nor generation. Note
onPanelClick is at the JVM method limit — new inline
click logic needs helper extraction (prefer shrinking
it). Layer 2 still base-blocked.

## Landing

Landed Dec 27, 2026 as remote 27c7512dc204ce5ff539beb3e32d8a5ada07506b (tree 8effe2e5d94a7cdb31ccef2a3484f7bc3bdff1e9, verified local=remote). Whole verify.sh: run 1 section 952 8/10 (two check-shape fixes) plus the standing GetMesh timing flake; run 2 section 952 all 10 PASS, no FAIL, harness + Android compile passed, native 127 expected (NDK gone). UNVERIFIED-ON-DEVICE.
