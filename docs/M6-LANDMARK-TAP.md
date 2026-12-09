# M6 step 178 — teleport to a landmark from the inventory view

Dec 9, 2026 (remote decb89680983b36dce1205b14f00afa7f9424621). The one inventory kind no wear
branch claimed after the script (step 177): a tap on a
landmark row answered "NOT WEARABLE", while every other
kind opened, wore, played, gestured or read — and the
landmark picker (step 21) already teleported to the same
rows, but only from the Landmarks folder. Landmarks are
the wearer's saved places; a viewer that can only reach
them from one folder makes the wearer navigate there
first, and a landmark misfiled into another folder could
not be reached by tapping it at all. This step teleports
from the tap, wherever the landmark sits. Still
UNVERIFIED-ON-DEVICE: first run on a Quest.

## What landed

- The model (`quest/xr/VrLandmarks.kt`): `isLandmarkItem(item)`
  (asset type 3 — `LANDMARK_ASSET_TYPE`, the picker's
  filter, keyed on the asset type alone, never the
  folder: the Landmarks folder is where the picker lists
  them, but a misfiled landmark — or one in a subfolder
  the wearer opened — is still a landmark, and the wire
  needs only the item id) + `landmarkEntryOf(item)` (the
  picker's entry for one inventory item, or null when
  the item is not a landmark — the entry carries the
  tapped row's item id, the base's rule, never the asset
  id, and never the first landmark sharing the name: two
  landmarks with the same name keep their ids distinct).
- The activity wiring (`QuestVrActivity.kt`): the `wearItem`
  branch before the wear dispatch, beside the notecard's
  and the script's — a landmark row calls
  `teleportToInventoryLandmark(item)`, which builds the
  entry and rides the picker's `sendTeleportLandmark`, so
  the status, the arrival and the fresh-login warning all
  read the same way in both places, and the step-139
  pending clear rides too. The arms still win over it:
  `wearItem` is only reached when DELETE, MOVE, COPY,
  GIVE, RENAME and NEW FOLDER are all disarmed, so a tap
  on a landmark while an arm is latched does the arm's
  action and never teleports.
- The status routing (`QuestVrActivity.kt`,
  `setTeleportStatus`): the inventory-open branch — a
  teleport sent from the inventory view writes its status
  to the inventory view the wearer is looking at, so the
  send, the arrival and the failure all land on its
  status line (the step-21 rule: the teleport listeners
  and the sends write to the view that is open). The
  teleport view's own status takes the same write, so the
  flat line — which reads `teleportStatus`, never the
  inventory status, because that status is shared by
  every inventory action and a wear would read as a
  teleport — and a later-opened teleport view both carry
  the same last result.

## What the wearer sees

- A tap on a landmark row in any folder teleports: the
  status says `TELEPORTING TO <name>...` (with the
  fresh-login warning appended while no event queue
  runs), then `ARRIVED IN <region>` when the arrival
  comes back, or `TELEPORT FAILED: <the simulator's
  reason>` — the same lines the picker shows.
- Not connected says `NOT CONNECTED` on the inventory
  view's status line, and the row stays where it is, so
  the wearer retries from it.
- A landmark row tapped while DELETE, MOVE, COPY, GIVE,
  RENAME or NEW FOLDER is armed does the arm's action,
  never a teleport.

## Honesty rules (all harness-checked)

- Which UUID the request carries: the landmark inventory
  item's `id` — the base's rule (step 21), proven in two
  places there. The entry keeps the item id and the model
  never invents one.
- Only asset-type-3 items are landmarks: a folder could
  hold other kinds (a misfiled item, a subfolder's link),
  and those never teleport — a tap on one reaches the
  wear dispatch, never the teleport.
- A tap sends the tapped row's item id, never the first
  match (two landmarks sharing a name keep their ids
  distinct).
- The folder is not part of the rule: a landmark in any
  folder teleports to itself. The picker still lists only
  the Landmarks folder's landmarks — the inventory view
  is the way to a misfiled one.
- A failed send leaves the inventory view open with the
  refusal on its status line, so the wearer retries from
  the same row instead of losing it.

## What is NOT here

- No picker change: the landmark picker (step 21) still
  lists the Landmarks folder only. The inventory view
  is the second way in, not a replacement.
- No wire change, no trunk file changed: the request is
  the picker's own `teleportLandmark`, and no new model
  file was needed — `VrLandmarks.kt` already held the
  entry and the folder rule.
- First run on a Quest.

## Verification

Harness section 232 (10 checks, 3188 total): the
classification (a landmark row claimed, an object /
notecard / script / texture row not); the entry (built
from the tapped row's id and name, carrying the item id
never the asset id, null for a non-landmark, two
same-name landmarks keeping distinct ids, a blank name
reading UNNAMED LANDMARK); the agreement (the picker
list and the inventory tap giving the same entry for the
same row); the folder rule (a landmark outside the
Landmarks folder still tapping to itself, a misfiled
non-landmark in the Landmarks folder never tapping as a
landmark); and the connect (the entry from a tapped row
sending a reliable TeleportLandmarkRequest with that
row's id, nothing before connect — the step-75 shape).
The Android compile + NDK compile + host probes + M2
verify ride `verify.sh`, as usual. Verify took one run:
exit 0, "M2 verify OK", first complete pass.

## Still owed

- First run on a Quest.
- The Asset Blacklist, per-account and persisted, only if Joe
  wants it (step-150 doc).

## Next

Unlisted — a landmark row now teleports from any folder
instead of answering "NOT WEARABLE"; the next genuinely
workable M6 piece is the next run's call.
