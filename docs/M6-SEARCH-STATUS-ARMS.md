# M6 step 893 — search confirms mirror their status lines

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire.

## Survey

Step 892's candidate: the same transient family in
remaining root-view switches beyond these — the search
views' join / add arms across their status writers and
landings, and any confirm named by a line another
surface's landing can write — for state judging neither
identity nor generation.

What already stood, now pinned:

- **The group join pending is named by its row**, the
  `(JOIN?)` suffix, not the status line — so status
  writers cannot unname it, and the writers that move
  the rows clear it: paging, FILTER clear and DONE, the
  reply landing, ALREADY A MEMBER, BACK. FILTER's
  keyboard keeps it with the suffix standing; a refused
  join send drops it before the refusal writes. The
  search-name arms on the parent views are radios
  already (membership step 888, friends step 890,
  teleport step 883) and their DONEs re-name them.
- **People / place / event / classified list carry no
  confirm.** A row opens a profile or detail; the
  profile excursion preserves the people line and BACK
  re-shows it; replies judge query id; place / event
  teleport asks die on BACK, row switch and the
  gone-detail fallback (step 877).
- **The classified detail's confirms already radio.**
  DELETE drops the edit draft, EDIT drops the delete
  pending, paging / TELEPORT / SNAPSHOT drop both, BACK
  and a fresh open clear both; the detail reply landing
  cannot meet a standing confirm, since neither can arm
  before the record lands.

The real set:

- **`setTeleportStatus` overwrote four naming lines
  without disarming.** It is the other surface's landing
  writer — teleport progress / arrival / failure route
  to the view standing open. The profile branch disarmed
  (step 887); the classified-detail branch wrote over
  the DELETE arm line / edit send line, the landmark
  branch over the create arm line, the inventory branch
  over the button confirms' line and the teleport line
  naming a search arm underneath, and the else branch
  over the PLACES / EVENTS / CLASSIFIEDS arm line. In
  each, the confirm stood lit unnamed and its next tap
  fired unseen. The classified-list / place / event
  branches write lines no confirm names and stood.
- **`sendTeleport`'s refusal wrote before its disarm.**
  A form refusal overwrote the search arm's naming line
  while the arm and draft stood; only a parseable send
  disarmed (step 883).

## Fix

- New `disarmClassifiedDetailArms(keep)` drops the
  DELETE pending mark and the edit draft sparing the
  named one; `disarmTeleportSearchArms` and
  `disarmInventoryButtonConfirms` gain the same `keep`
  shape, each with its keyboard-keep helper
  (`classifiedDetailArmKeyboardKeep`,
  `teleportSearchArmKeyboardKeep`,
  `inventoryArmKeyboardKeep`) — a standing keyboard
  draft stands, its DONE re-names it (the membership
  rule, step 888).
- `setTeleportStatus` disarms in the classified-detail,
  landmark (create arm, sparing its keyboard), inventory
  (button confirms and the search arms, both lines
  written) and else (search arms) branches.
- `sendTeleport` disarms before either write, refusal
  or send.

## Verify

Harness section 947 (10 checks, 9983 total): the doc is
referenced; the three helpers' keep shapes; the landing
branches disarm; the refusal disarms first; and the
stood pins above (group join, classified radio, search
radio, no-confirm views) hold. Two stale pins updated
for the helpers' new `keep` signatures (teleport arms,
inventory arms). Whole verify.sh: harness + Android
compile pass, native 127 expected (NDK gone).

Next: first Quest run (arm DELETE on an own classified,
let a teleport arrival land — DELETE unlit, next tap
re-names; type a places search, DONE, let an arrival
land — PLACES unlit, next tap re-latches; arm NEW
LANDMARK, DONE, arrival lands — next tap opens the
keyboard, nothing creates; arm EMPTY TRASH, arrival
lands — next tap re-arms; arm PLACES, DONE, tap
TELEPORT with a bad form — refusal shows, PLACES unlit).
Candidate: same transient family in remaining root-view
switches beyond these (the sit / lure / request /
history sub-views' arms across their status writers and
landings, and any confirm named by a line another
surface's landing can write), for state judging neither
identity nor generation. Layer 2 still base-blocked.

## Landing

Remote 7a8dc2cd794cf50f468c458eb86d88e8de7ebe58,
tree dd88d8cfef652c161bbe796af532f01bd35214c7
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after the patch.
Harness section 947, 10 checks, 9983 total; whole
verify.sh run 1 section 947 8/10 (marker span too
short + stale count pin, fixed); run 2 section 947
all 10 PASS with one unrelated connect timing FAIL
(passed runs 1+3); run 3 section 947 all 10 PASS,
no FAIL, harness + Android compile passed (set -e
reached native), native 127 expected (NDK gone).
Local e4fe10a1. UNVERIFIED-ON-DEVICE.
