# M6 parity — the inventory skeleton, step 12

Landed Dec 5, 2026 (remote 8099ab12). Step 12 host-verified by ProbeHarness
section 66 (11 checks, harness 1116 total).
Still UNVERIFIED-ON-DEVICE:
nothing here has run on a Quest.

## What landed

The inventory skeleton: the login reply already carried the
resident's inventory root folder id and the system folders
(`inventory-root` + `inventory-skeleton`, parsed by the
vendored trunk's `LoginClient.parseResult` into
`LoginResult.inventoryRootId` + `inventorySkeleton`) — but
the shell dropped both on the floor. This step keeps them.

- **The pure model** — `app/linkpoint/quest/xr/VrInventory.kt`:
  `VrInventory` wraps the trunk's `InventoryState` (the flat
  viewer's own inventory state — root id + folders keyed by
  id) and adds only the shell's resolution on top of it:
  `folderByType(typeDefault)` (the first folder in skeleton
  order carrying that type) and `callingCardFolderId` — the
  flat viewer's chain, never invented: the folder with
  `typeDefault == 2` (`CALLING_CARD_FOLDER_TYPE`), falling
  back to the inventory root, then to the zero UUID.
  `fromLogin(rootId, skeleton)` builds it from a login reply
  (an unparseable root reads as no root; a duplicate folder
  id keeps the first entry in skeleton order), and
  `hasSkeleton` says whether login carried any inventory at
  all.
- **The login binding** — `CoreLoginResult.LoggedIn` now
  carries `inventoryRootId` + `inventorySkeleton`, and
  `TrunkCoreLogin` forwards them straight from the
  `LoginResult` — the same "straight from the reply, never
  invented" rule the region facts already follow.
- **The activity** — `QuestVrActivity` holds the skeleton in
  a volatile `inventory` (`VrInventory.EMPTY` until login),
  set from the login result on every fresh login (a new
  account is a new inventory), and `answerFriend` passes
  `inventory.callingCardFolderId` to the region connect's
  `answerFriendshipOffer` — so an accepted friendship offer
  now files the calling card in the real folder instead of
  the zero UUID. The parameter default stays the zero UUID
  for a caller with no inventory; the send is well-formed
  either way.
- **The doc catch-up** — the step-10 notes that said the
  shell had no inventory skeleton yet (`VrFriendshipOffer.kt`,
  `RegionConnect.answerFriendshipOffer`, `QuestVrActivity
  .answerFriend`, docs/M6-CHAT.md step 10) now say the
  skeleton landed here and the activity supplies the real
  folder.

## The wire (vendored trunk — nothing re-derived)

No new wire code: `LoginClient.parseResult` already parsed
`inventory-root` (the first struct's `folder_id`) and
`inventory-skeleton` (each folder's `folder_id` /
`parent_id` / `name` / `type_default` / `version` into
`InventoryFolder`, dropping folders with unparseable ids),
and `Messages.acceptFriendship` already carried the
calling-card folder. This step only keeps what the reply
already sent and hands it to the answer that already took
it. The harness's login fixture (`SUCCESS_XML`) now carries
two skeleton folders — Calling Cards (type 2) and Trash
(type 14) — so the parse is exercised end to end: XML →
`LoginClient.parseResult` → `TrunkCoreLogin` → `LoggedIn`
→ `VrInventory` → `FriendSend` → AcceptFriendship bytes.

## Honesty rules (all harness-checked)

- The root id is a string in the reply and a UUID here: an
  unparseable root reads as no root, never as a guessed
  folder — the chain falls through to the zero UUID, and
  the answer still sends.
- A skeleton with no type-2 folder falls back to the root;
  a reply with neither falls back to the zero UUID. The
  fallback is the flat viewer's chain, in order — never a
  folder the grid did not send.
- `hasSkeleton` is false on the empty model: no root and no
  folders means login carried no inventory at all, and the
  shell says so instead of pretending the zero UUID is a
  folder.
- A folder type claimed twice resolves to the first folder
  in skeleton order carrying it, and a duplicate folder id
  keeps the first entry — the grid sends each system folder
  once, so either rule only bites on a malformed reply,
  and first-in-order is the deterministic answer then.
- The inventory is per-account, not per-region: a fresh
  login replaces it, and it stands across Exit VR like the
  logs stand until the next login — the skeleton belongs to
  the account, not the region.

## Still owed

- Folder contents: fetching a folder's descendents over the
  FetchInventoryDescendents2 capability (already in the
  trunk's `Caps.WANTED` list) — the skeleton is only the
  folders, not what is in them.
- An inventory view in VR (browsing folders, wearing items)
  — that is a later M6 step, not this one.
- First run on a Quest.
