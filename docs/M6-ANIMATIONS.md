# M6 parity, step 33 — play / stop our own inventory animations (Dec 6, 2026)

Remote: d226c7f379564919dddaca6fb77f813411d67297 (tree 6e209040, parent ba23a4e5).

The wearer's own inventory animations, played and stopped from
the inventory view: a tap on an animation item plays it; a tap
on one already playing stops it. No new panel, no new button —
animations live in inventory, so the inventory view is where
the wearer reaches them.

## What it is

- The pure-Kotlin `VrAnimations` model (`xr/VrAnimations.kt`):
  the Animations system folder (`typeDefault == 20`,
  `FT_ANIMATION` — the `llfoldertype.h` table the base's
  `InventoryOrphans` cites, where the folder type mirrors the
  asset type exactly as the Landmarks folder's 3 mirrors
  `AT_LANDMARK` and the calling-card folder's 2 mirrors its
  type) resolved through `VrInventory.folderByType`, and the
  animation items inside it (asset type 20, `AT_ANIMATION` —
  the trunk's `InventoryItem` table), sorted by name.
  `animationEntryOf(item)` is the tap dispatch's test: an
  entry only when the asset type is 20 and the asset id is
  non-null (a zero `asset_id` in the fetch reply reads as
  null, step 13). A blank name reads "UNNAMED ANIMATION".
- The region connect's `playAnimation(assetId, start)`
  (`session/RegionConnect.kt`): a reliable `AgentAnimation`
  (High 5) carrying the animation **asset id** — the trunk
  builder's shape, and the base's: the animation asset, not
  the inventory item — with `start` true to play and false
  to stop. False when not connected.
- The activity (`QuestVrActivity.kt`): `toggleAnimation`
  taps on the echo's word — an animation whose asset id the
  simulator currently reports active stops, any other plays.
  The inventory tap dispatch reaches it through `wearItem`,
  which hands animation items to `toggleAnimation` before
  the wear-kind dispatch (without the branch an animation
  would answer "NOT WEARABLE", because no wear kind claims
  it). The status names the request ("PLAYING <name>" /
  "STOPPED <name>") the moment the send succeeds, "NOT
  CONNECTED" when there is nowhere to send.
- The playing mark: `playingAnimationIds`, fed wholesale
  from the AvatarAnimation echo (M6 step 32) in the same
  `onAvatarAnimation` callback that confirms the sit pose —
  the echo's set includes the locomotion ids, and the row
  only marks when its own animation asset id stands in the
  set, so a walk or sit id never marks a row. The inventory
  panel's `InventoryPanelState` carries the set, and a
  playing animation's row reads " (PLAYING)" after its name.
  The mark follows the echo, not the tap: a refused play
  never reads as playing. A fresh login clears the set — it
  belongs to the old session, and the rows stay unmarked
  until the next echo says otherwise.

## Verification

ProbeHarness section 87 (11 checks, harness 1411 total):
the folder / asset type constants (20 / 20); the list from
the Animations folder, sorted by name, carrying the asset
ids; empty without an Animations folder, or until its
contents are fetched; non-animation asset types and null
asset ids excluded; the "UNNAMED ANIMATION" label fallback;
`animationEntryOf` null for a gesture item and for a null
asset id; `playAnimation` sending a reliable AgentAnimation
with the agent / session ids, count 1, the asset id, start
true, and the trailing zero (and start false for the stop);
nothing sent before connect; the inventory render marking
exactly the row whose asset id the playing set holds, and
changing nothing for an unrelated active id.

## What is NOT in this step

- No gesture activation (ActivateGestures, Low 316): this
  step plays inventory animations directly, it does not
  activate the wearer's gesture set — gestures answer chat
  triggers, and that is a later step if the queue wants it.
- No built-in animation picker: the UUIDs of the viewer's
  built-in social animations are not pinned anywhere in
  the repo family, and this step invents none — only the
  wearer's own inventory animations play, whose asset ids
  the grid itself supplied.
- No Layer 2: other residents see the animation through the
  grid's own AvatarAnimation broadcast, not through any
  shell pose stream — the same broadcast the echo reads.
- First run on a Quest still owed, like everything else
  here.

Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
