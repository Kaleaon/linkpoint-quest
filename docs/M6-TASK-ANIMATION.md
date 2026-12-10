# M6 step 195 — play / stop an animation from the object's contents view

Dec 10, 2026 (remote e9a4c03406c78738d2e47d4ea179250004e8f4cd). An animation row in an
object's contents answered "NOT READABLE", while the same
animation in the inventory played since step 33 — and an
animation is the one contents kind that needs no inventory
item at all: `AgentAnimation` carries the asset id alone,
so a dance sitting inside a HUD or a pose stand can play
straight from the object that holds it, without taking it
into inventory first. This step plays it from the tap.
Still UNVERIFIED-ON-DEVICE: first run on a Quest.

## What landed

- The model (`quest/xr/VrTaskInventory.kt`):
  `isTaskAnimationItem(item)` (asset type 20 with a real
  asset id, keyed on the asset type alone, never the
  folder: the step-33 rule, the same shape as
  `animationEntryOf` for inventory items, so a misfiled
  animation inside an object plays exactly like one in
  the inventory) + `taskContentsRowOpens` (a reader
  kind, a texture, a sound or a playable animation — the
  one rule the renderer and the dispatch share, so a row
  that opens something draws bright and a row that
  answers "NOT READABLE" draws dim). Unlike the texture
  and sound kinds, whose previews refuse a missing asset
  themselves, the animation kind requires the asset id:
  `AgentAnimation` names nothing else, so an animation
  with no asset id could never play — its row stays dim
  and answers "NOT READABLE" instead of drawing bright
  for a tap that sends nothing. `isTaskItemReadable` is
  unchanged: an animation is not readable — play/stop is
  not a reader.
- The view (`quest/xr/VrTaskInventoryPanel.kt`): no
  change — the row brightness already rides
  `taskContentsRowOpens`, so a playable animation row
  draws bright beside the scripts, notecards, textures
  and sounds now, and an assetless one still draws dim.
- The activity wiring (`QuestVrActivity.kt`): the
  contents dispatch's Row branch gains the animation arm
  after the sound arm and before the "NOT READABLE"
  refusal — an animation row calls
  `toggleAnimation(taskItemToInventoryItem(item),
  fromContents = true)`, the step-33 toggle with its
  status riding the contents view's own line
  (`taskContentsStatus`) instead of the inventory view's,
  the line the wearer is actually looking at. Play vs
  stop still rides the simulator's AvatarAnimation echo
  (`playingAnimationIds`), never the tap, so a refused
  play never reads as playing and a second tap stops
  exactly what the grid says is running. The contents
  row carries no "(PLAYING)" mark — the status line
  ("PLAYING <name>" / "STOPPED <name>" / "NOT CONNECTED")
  is its confirmation.

## What the wearer sees

- A tap on a playable animation row in an object's
  contents plays it on their avatar; a tap on one the
  grid already reports active stops it. The contents
  view's status line names the request at once.
- A playable animation row draws bright in the contents
  list now, beside the scripts, notecards, textures and
  sounds; an assetless animation, object, landmark or
  setting row still draws dim and still answers "NOT
  READABLE".

## Honesty rules (all harness-checked)

- Only asset-type-20 items with a real asset id toggle:
  a script, notecard, texture, sound, gesture, object,
  landmark or setting never plays — a tap on one reaches
  its own opening or the "NOT READABLE" refusal.
- The folder is not part of the rule: an animation
  inside any object plays, including one the wearer
  never owned in inventory at all — the wire names the
  asset, not an inventory item.
- Play/stop is not a reader: `isTaskItemReadable` stays
  false for an animation, so no reader state ever
  attaches to a played animation.
- The status line is the starting view's: a toggle from
  the contents writes on the contents view, never on
  the inventory view.

## What is NOT here

- No "(PLAYING)" mark on the contents row: the inventory
  row's mark rides the echo through the inventory
  panel's state; the contents panel carries no playing
  set yet, so the status line is the confirmation. A
  later chunk if the row needs it.
- No gesture activation from the contents: a gesture
  (asset type 21) still answers "NOT READABLE" —
  `ActivateGestures` carries the inventory item id,
  which a task item does not have, so that route cannot
  ride the bridge the way the animation's asset-only
  wire does.
- No wire change, no trunk file changed: the send is
  the step-33 `playAnimation` the region connect already
  carries, so no SEAM entry is owed.

## Verification

Harness section 249: 4 checks; 3390 checks total, 0
failures, exit 0, "M2 verify OK" (one run). The kind rule
(only a playable animation toggles — a nine-kinds table
plus a blank-named animation and the assetless refusal);
the animation not being readable, with the row opening
exactly while playable; the bridge (the asset id carried
to the toggle, `animationEntryOf` accepting the mapped
item); and the render (a playable animation row bright,
an assetless one dim). The updated section-247 row-opens
check (an assetless animation row stays closed) passed
too. The Android compile + NDK compile + host probes +
M2 verify ride `verify.sh`, as usual — the Dec 10, 2026
run: exit 0, "M2 verify OK", all four section-249 PASS
lines in the output.

## Still owed

- First run on a Quest.
- The Asset Blacklist, per-account and persisted, only
  if Joe wants it (step-150 doc).

## Next

Unlisted — the next genuinely workable M6 piece is the
next run's call.
