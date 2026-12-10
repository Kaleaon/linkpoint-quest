# M6 step 197 — open a resident's profile from a calling card in the object's contents

Dec 10, 2026 (remote ae17ff2852d2ae08627da46c6d0c5f470ba7843b). A
calling-card row in an object's contents answered
"NOT READABLE", while the same card in the inventory
opened its resident's profile since step 179. The tap
now opens it the step-179 way. Still
UNVERIFIED-ON-DEVICE: first run on a Quest.

## What landed

- The model (`quest/xr/VrTaskInventory.kt`):
  `isTaskCallingCardItem` — a calling card, asset type
  2, keyed on the asset type alone, never the folder,
  the step-179 shape, so a misfiled card inside an
  object opens its resident exactly like one in the
  inventory. `taskContentsRowOpens` gains the card, so
  the row draws bright beside the scripts, notecards,
  textures, sounds and animations; `isTaskItemReadable`
  is unchanged — a profile is not a reader.
- The activity wiring (`QuestVrActivity.kt`): the
  contents-dispatch Row branch gains the calling-card
  arm after the animation arm and before the
  "NOT READABLE" refusal —
  `openCallingCardProfile(taskItemToInventoryItem(item),
  fromContents = true)`, the step-179 open. The profile
  draws over the contents (its pixels and dispatch
  branches already sit above the contents') and its
  BACK falls back to the contents underneath.
  `openCallingCardProfile` gains `fromContents`: a card
  naming nobody refuses "NO RESIDENT" on the contents
  view's own line instead of the inventory view's —
  the sound/animation status-sink shape (steps
  194/195).

## What the wearer sees

- A calling card inside an object — a giver box, a
  vendor, a tip jar naming its owner — draws bright;
  tapping it opens that resident's profile over the
  contents list, and BACK returns to the list.
- A card with no asset id still claims the tap and
  answers "NO RESIDENT" on the contents status line,
  never a profile for a zero id and never the generic
  "NOT READABLE".

## Honesty rules (all harness-checked)

- The profile request carries the card's asset id
  alone (the resident's id, `callingCardPeerIdOf` on
  the bridged item), so no inventory item is needed —
  unlike a gesture or a landmark, whose wire carries
  the inventory item id a task item does not have;
  those stay out of the contents view.
- The peer id is the asset id, never the task item
  id: two cards sharing a name keep their residents
  distinct, and the tap opens the tapped row's
  resident.
- No new wire, no trunk file changed: the profile
  open already stood, so no SEAM entry is owed.

## What is NOT here

- No gesture activation or landmark teleport from
  the contents: unchanged — `ActivateGestures` and
  `TeleportLandmarkRequest` carry the inventory item
  id a task item does not have.

## Verification

Harness section 251: 4 checks; 3397 checks total, 0
failures, exit 0, "M2 verify OK" (one run). The kind
rule (only asset type 2 opens a profile, an assetless
card still claims the tap); the reader split (a card
is not readable, its row opens, an object row does
not); the bridge (the resident rides the asset id,
never the item id; a null or zero asset id names
nobody); and the render (a calling-card row draws
bright, an object row dim). The Android compile + NDK
compile + host probes + M2 verify ride `verify.sh`,
as usual — the Dec 10, 2026 run: exit 0, "M2 verify
OK", all four section-251 PASS lines in the output.

## Still owed

- First run on a Quest.
- The Asset Blacklist, per-account and persisted, only
  if Joe wants it (step-150 doc).

## Next

A snapshot in the contents previews as step 198
(docs/M6-TASK-SNAPSHOT-PREVIEW.md); the next genuinely
workable M6 piece is the next run's call.
