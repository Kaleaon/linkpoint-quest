# M6 step 198 — preview a snapshot from the object's contents view

Dec 10, 2026 (remote 5aaaaa65c471b711522b37c5674ce91be28065f4). A snapshot row in an object's contents answered
"NOT READABLE" while the same snapshot in the inventory previewed
since step 187, and the GetTexture fetch carries the asset id
alone, so no inventory item is needed (unlike a gesture or a
landmark, whose wire carries the inventory item id a task item
does not have). Still UNVERIFIED-ON-DEVICE: first run on a Quest.

## What landed

- The model is `isTaskSnapshotItem` (`VrTaskInventory.kt` — asset
  type 15, keyed on the asset type alone, the step-187 rule, so a
  snapshot inside an object previews exactly like one in the
  inventory; a texture, type 0, is never a snapshot — the kinds
  stay disjoint even though they share the preview panel) +
  `taskContentsRowOpens` (a reader kind, a texture, a sound, a
  playable animation, a calling card or a snapshot — the one rule
  the renderer and the dispatch share, so the row draws bright);
  `isTaskItemReadable` is unchanged, a snapshot is not readable —
  the preview is not a reader. An assetless snapshot still claims
  the tap and refuses "NO ASSET ID" on the preview's own line,
  the texture shape.
- The contents panel's row brightness already rode
  `taskContentsRowOpens`, so no panel change was needed — a
  snapshot row draws bright beside the scripts, notecards,
  textures, sounds, animations and calling cards now.
- The activity's contents-dispatch Row branch gains the snapshot
  arm after the calling-card arm and before the "NOT READABLE"
  refusal — `openSnapshotPreview(taskItemToInventoryItem(item))`,
  the step-187 open unchanged: its refusals ride the preview's
  own status line, so no `fromContents` sink is owed (the
  texture's shape, step 193). The preview draws over the
  contents (its pixels/dispatch branches already sit above the
  contents') and BACK falls back to it.
- No new wire, no trunk file changed, so no SEAM entry is owed.

## Verify

Harness section 252 (4 checks, 3401 total). Verify took two
attempts: the first failed at exactly one check, section 247's
row-opens table, which pinned a snapshot row closed; fixed by
updating that table (snapshot and calling card now open), no
behaviour change. The second passed, exit 0, "M2 verify OK",
all four section-252 PASS lines in the output.

## What is NOT here

- Gesture activation and landmark teleport from contents stay
  out: their wire carries the inventory item id a task item
  does not have.
- The Asset Blacklist, per-account and persisted, only if Joe
  wants it (step-150 doc).
- Copying a contents item to inventory landed as step 199
  (docs/M6-TASK-COPY.md) — the route for the kinds whose wire
  needs an inventory item.
