# M6 step 179 — open a resident's profile from a calling card in the inventory view

Dec 9, 2026 (remote aed57c24). The one inventory kind no wear
branch claimed after the landmark (step 178): a tap on a
calling-card row answered "NOT WEARABLE", while every
other kind opened, wore, played, gestured, read or
teleported — and the stock viewer opens a profile from
a card, so a wearer holding a friend's card had no way
to reach that friend's profile from the inventory view
at all. A calling card is a resident's address in the
inventory; a viewer that cannot open it makes the card
a dead row. This step opens the profile from the tap.
Still UNVERIFIED-ON-DEVICE: first run on a Quest.

## What landed

- The model (`quest/xr/VrCallingCard.kt`):
  `CALLING_CARD_ASSET_TYPE` (2 — the trunk's
  `Models.kt` table: 2 → "Calling Card"; Lumiya's
  `SLAssetType` enum carries the same ordinal) +
  `isCallingCardItem(item)` (asset type 2, keyed on the
  asset type alone, never the folder: the Calling Cards
  folder is where the grid files them, but a misfiled
  card — or one in a subfolder the wearer opened — is
  still a card, and the profile request needs only the
  asset id) + `callingCardPeerIdOf(item)` (the resident
  the card names — its asset id — or null when the item
  is not a card, or when the card carries no asset id:
  null, or the zero UUID the step-13 fetch reads as
  null; the item id is never the answer, it names the
  card, not the resident).
- Which UUID the request carries: the card's asset id.
  The inventory model says so — the item is a wrapper
  around the asset, and a calling card's asset IS the
  avatar — and the behaviour proves it two ways: the
  Second Life wiki names the open twice ("In the
  Inventory window, right-click a calling card, and
  select Open" opens the Profile; "Open someone's
  profile by double-clicking their calling card in your
  inventory"), and Lumiya's own profile flow reads the
  entry's assetUUID as the avatar id (`applyProfilePic`
  in `InventoryFragment` passes the entry's assetUUID
  where the profile's avatar id goes). The flat Android
  viewer carries no calling-card tap to prove it
  against, so the rule rides as wiki-verified +
  Lumiya-verified, and the harness pins the mapping, so
  a grid that sent anything else would show up as a
  profile request for the wrong id — which the view
  would answer with COULD NOT LOAD, never a wrong
  profile.
- The activity wiring (`QuestVrActivity.kt`): the
  `wearItem` branch before the wear dispatch, beside
  the notecard's, the script's and the landmark's — a
  calling-card row calls `openCallingCardProfile(item)`,
  which rides the step-46 `openProfile` for the
  resident the card names, so the profile opens over
  the inventory view and BACK returns to the inventory
  underneath, like over the IM thread and the member
  detail. A card with no asset id refuses with "NO
  RESIDENT" on the inventory view's status line instead
  of asking the grid for an id it never sent — a real
  card always carries its resident's id, so only a
  malformed record reaches the refusal. The arms still
  win over it: `wearItem` is only reached when DELETE,
  MOVE, COPY, GIVE, RENAME and NEW FOLDER are all
  disarmed, so a tap on a card while an arm is latched
  does the arm's action and never opens a profile.
- The click dispatch (`QuestVrActivity.kt`,
  `onPanelClick`): the profile branch moved above the
  inventory view's (the step-67 rule) — before the
  move the inventory dispatch ran first and would have
  swallowed the profile's BACK tap (and any tap on the
  profile at all) while the profile stood over the
  inventory. The branch now sits above the notecard,
  the script and the inventory branches, which mirrors
  the pixels provider, where the profile branch already
  sat above all three — while the profile is up, no
  click reaches the view underneath it. The move is a
  pure relocation plus the comment naming the inventory
  view as a third opener; no dispatch logic changed.

## What the wearer sees

- A tap on a calling-card row in any folder opens that
  resident's profile: the same NAME / BORN / PARTNER /
  ABOUT / URL view the chat line and the member detail
  open, with OFFER TELEPORT / MUTE / PAY / ADD FRIEND
  on its composer row, and BACK returning to the
  inventory view underneath.
- A card that names nobody says `NO RESIDENT` on the
  inventory view's status line, and the row stays where
  it is.
- Not connected says `NOT CONNECTED` on the profile's
  status line (the step-46 rule), and the RETRY button
  re-asks from the same view.
- A calling-card row tapped while DELETE, MOVE, COPY,
  GIVE, RENAME or NEW FOLDER is armed does the arm's
  action, never a profile.

## Honesty rules (all harness-checked)

- Which UUID the request carries: the card's asset id
  — the resident — never the item id. The model never
  invents one: a card with no asset id yields null, and
  the tap refuses instead of asking for a zero id.
- Only asset-type-2 items are calling cards: a folder
  could hold other kinds (a misfiled item, a subfolder's
  link), and those never open a profile — a tap on one
  reaches the wear dispatch, never the profile.
- A tap opens the tapped row's resident, never the
  first match (two cards sharing a name keep their
  residents distinct).
- The folder is not part of the rule: a card in any
  folder opens its resident. The Calling Cards folder
  is where the grid files them — the inventory view is
  the way to a misfiled one.
- A failed send leaves the profile open with the
  refusal on its status line, so the wearer retries
  from the same view instead of losing it.

## What is NOT here

- No IM / lure / friend-request from the card itself:
  the profile view carries those (IM from the thread,
  OFFER TELEPORT / ADD FRIEND on the composer row), so
  the card is the way in, not a second copy of them.
- No wire change, no trunk file changed: the request is
  the step-46 profile's own `AvatarPropertiesRequest`,
  and no new panel file was needed — the step-46 view
  already draws the profile.
- First run on a Quest.

## Verification

Harness section 233 (11 checks, 3199 total): the
classification (a calling-card row claimed, an object /
notecard / script / landmark / texture / sound row not;
the trunk's own label table agreeing asset type 2 is a
calling card); the peer id (carrying the card's asset
id, never the item id, null for no asset id and for the
zero asset id, null for a non-card even with an asset
id, two same-name cards keeping distinct residents);
the folder rule (a card outside the Calling Cards
folder still opening its resident, a misfiled non-card
in the folder never opening a profile); and the connect
(the peer id from a tapped card sending a reliable
AvatarPropertiesRequest with that id, 48 bytes, the
step-46 shape). The Android compile + NDK compile +
host probes + M2 verify ride `verify.sh`, as usual.
One run, exit 0, "M2 verify OK": harness 3199 checks,
0 failures (section 233 all 11 PASS); Android compile
clean (pre-existing warnings only); NDK compile and the
host probe / session / swapchain / copy / face tests
green.

## Still owed

- First run on a Quest.
- The Asset Blacklist, per-account and persisted, only if Joe
  wants it (step-150 doc).

## Next

Unlisted — a calling-card row now opens its resident's
profile instead of answering "NOT WEARABLE"; the next
genuinely workable M6 piece is the next run's call.
