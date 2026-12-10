# M6 step 196 — the contents animation row's "(PLAYING)" mark

Dec 10, 2026 (remote e4d36952700c99e514a0c29746864a38d2ca67f8). Step 195 played
or stopped an animation from an object's contents, but its
row carried no mark — the status line was the only
confirmation, and once it scrolled the wearer could not
tell from the list what was running. This step is the
step-195 doc's named later chunk: the contents row now
reads " (PLAYING)" exactly like the inventory row has
since step 33. Still UNVERIFIED-ON-DEVICE: first run on
a Quest.

## What landed

- The model (`quest/xr/VrTaskInventory.kt`):
  `isTaskAnimationPlaying(item, playingAnimationIds)` —
  only a playable animation (`isTaskAnimationItem`, asset
  type 20 with a real asset id) whose asset id the
  simulator's AvatarAnimation echo currently reports
  active. `taskContentsRowLine` gains the echo set
  (default empty, so every existing caller is unchanged)
  and appends " (PLAYING)" after "NAME (TYPE)" while the
  mark stands — a blank-named animation reads
  "Animation (PLAYING)", never a blank row.
- The view (`quest/xr/VrTaskInventoryPanel.kt`):
  `TaskInventoryPanelState` carries `playingAnimationIds`
  — the same set the inventory panel carries — and the
  row render passes it to `taskContentsRowLine`. The
  pixels cache already keys on the whole state, so an
  echo landing while the contents view is open redraws
  the mark with no extra invalidation.
- The activity wiring (`QuestVrActivity.kt`): the
  contents state now passes the activity's
  `playingAnimationIds` (the AvatarAnimation echo's set,
  step 32/33), and `toggleAnimation`'s comment records
  that the contents mark follows the same echo.

## What the wearer sees

- An animation playing on their avatar — started from
  the contents, the inventory, or anywhere else — reads
  "Wave (Animation) (PLAYING)" in the object's contents
  list; stopping it clears the mark when the echo lands.
- The status line still names the request at tap time;
  the mark is the grid's confirmation, not the tap's.

## Honesty rules (all harness-checked)

- The mark is the echo's word, never the tap's: a
  refused play never marks, and a stop clears only on
  the echo — the inventory row's step-33 rule.
- Only a playable animation marks: a sound or gesture
  sharing the asset id never does, and neither does an
  assetless animation (it could never have played).
- No new wire, no trunk file changed: the echo set
  already stood in the activity, so no SEAM entry is
  owed.

## What is NOT here

- No gesture activation from the contents: unchanged
  from step 195 — `ActivateGestures` carries the
  inventory item id a task item does not have.

## Verification

Harness section 250: 3 checks; 3393 checks total, 0
failures, exit 0, "M2 verify OK" (one run). The mark
rule (only an echo-active playable animation marks — a
sound/gesture sharing the asset id and an assetless
animation never do); the row line (named, blank-named
and non-animation rows); and the render (the marked row
draws more bright text than the unmarked one). The
Android compile + NDK compile + host probes + M2 verify
ride `verify.sh`, as usual — the Dec 10, 2026 run: exit
0, "M2 verify OK", all three section-250 PASS lines in
the output.

## Still owed

- First run on a Quest.
- The Asset Blacklist, per-account and persisted, only
  if Joe wants it (step-150 doc).

## Next

Unlisted — the next genuinely workable M6 piece is the
next run's call.
