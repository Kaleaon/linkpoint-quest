# M6, step 34 — activate / deactivate our own inventory gestures (Dec 6, 2026)

Remote: f5c99a78f5cc611029918ed5c8be545fbc811537 (tree f5c8429cb834034ab558f50a4379869e13dd8d0e, parent df3ea8868300452549532f54695c18a0b08980c4).

The wearer's gestures, tapped in the inventory view to
activate — or deactivate, when this login already
activated one — through the region connect. A gesture
answers its chat trigger: activating one does not play it
at once. The animation it triggers reaches the wearer
through the grid's own AvatarAnimation broadcast, the same
broadcast the step-32 echo reads — so the animation row,
not the gesture row, is what reports the gesture's
animation playing.

## The wire

- `ActivateGestures` (Low 316): reliable, agent data +
  a u32 0 + a count + one (item id, asset id, u32 0)
  triple per gesture. The trunk builder
  (`Messages.activateGestures`) carries a list of
  item-id / asset-id pairs; the shell sends one pair —
  the tapped gesture's inventory item id and its asset
  id. Both ids matter: the item id is the inventory row,
  the asset id is the gesture that plays.
- `DeactivateGestures` (Low 317): reliable, agent data +
  a u32 0 + a count + one (item id, u32 0) pair per
  gesture. The trunk builder
  (`Messages.deactivateGestures`) carries a list of item
  ids; the shell sends one.

No incoming message reports the active gesture set, so
there is no echo to follow — unlike the animation rows,
whose " (PLAYING)" mark follows the simulator's
AvatarAnimation echo (M6 steps 32–33). The active set is
this login's own record, written only when the send
succeeds and cleared on a fresh login.

## The model

`VrGestures.kt` (pure Kotlin, no Android imports):

- `GESTURES_FOLDER_TYPE = 21` (`FT_GESTURE`,
  `llfoldertype.h`) — the folder type mirrors the asset
  type, the same rule the Animations folder's 20,
  the Landmarks folder's 3, and the calling-card
  folder's 2 follow.
- `GESTURE_ASSET_TYPE = 21` (`AT_GESTURE` — the trunk's
  `InventoryItem` table: "20 animation, 21 gesture").
- `GestureEntry` (item id, asset id, name) with the
  `label` fallback "UNNAMED GESTURE" for a blank name.
- `gestureEntryOf(item)`: null for a non-gesture asset
  type or a null asset id (a zero `asset_id` in the fetch
  reply reads as null, step 13) — the inventory view's
  tap dispatch uses this to decide whether a tap
  activates a gesture or wears the item.
- `gestures(inventory)`: the Gestures folder's gesture
  items, sorted by name. Empty without a Gestures folder
  in the skeleton, or until its contents are fetched.

## The activity

- `wearItem` gains the gesture branch after the
  animation branch: a gesture tap goes to
  `toggleGesture` instead of the wear dispatch, so a
  gesture never answers "NOT WEARABLE".
- `toggleGesture`: the tap toggles on this login's own
  record — an item id already in `activeGestureItemIds`
  deactivates, any other activates. The status names the
  request ("GESTURE <name>" / "GESTURE OFF <name>") the
  moment the send succeeds; a send with nowhere to go
  says "NOT CONNECTED", red, and sends nothing. The set
  is written only on a successful send, so a refused
  send never marks the row.
- `activeGestureItemIds` (`@Volatile`, like the worn
  sets and the playing-animation set) is cleared on a
  fresh login — the set belongs to the old session, and
  the grid sends no gesture list to rebuild it from.
- The inventory view passes the set to the pixels
  provider; a gesture row reads " (ACTIVE)" while its
  item id stands in it.

## The panel

`VrInventoryPanel.kt`: `InventoryPanelState
.activeGestureItemIds` + the " (ACTIVE)" row mark. The
mark follows the row's own item id — an active set
holding an id no row carries changes nothing.

## What this step does not do

- No gesture trigger editing or creation — the grid
  owns the gesture asset, its trigger, and its
  animation / sound / chat. The shell only activates
  and deactivates what the wearer already owns.
- No built-in gesture picker — the built-in gestures
  are not pinned anywhere in the repo family and this
  step invents none.
- No Layer 2 — other residents hear the gesture's chat
  and see its animation through the grid's own
  broadcasts, the same broadcasts the chat log and the
  step-32 echo read.

## Verification

Host-verified by ProbeHarness section 88 (11 checks,
harness 1422 total): the constants (21 / 21); the list
sorted by name carrying the item and asset ids; empty
without a Gestures folder or until its contents are
fetched; non-gesture asset types and null asset ids
excluded; the label fallback; `gestureEntryOf` nulls;
`activateGesture` sending a reliable ActivateGestures
with agent / session, u32 0, count 1, the item id, the
asset id, u32 0; `deactivateGesture` sending a reliable
DeactivateGestures with agent / session, u32 0, count 1,
the item id, u32 0; nothing sent before connect; the
render marking exactly the row whose item id the active
set holds, and changing nothing for an unrelated active
id.

Everything here is UNVERIFIED-ON-DEVICE until a real
Quest runs it.
