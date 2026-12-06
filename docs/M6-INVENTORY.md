# M6 parity — the inventory skeleton, step 12, folder contents, step 13, and the inventory view, step 14

Landed Dec 5, 2026 (remote 8099ab12 for step 12; remote
bf0cd7a2 for step 13; remote 0b117959 for step 14). Steps 12 + 13 +
14 host-verified by ProbeHarness
sections 66 (11 checks) + 67 (17 checks) + 68 (13 checks,
harness 1146 total).
Still UNVERIFIED-ON-DEVICE:
nothing here has run on a Quest.

## Step 14 — the inventory view in VR

The skeleton and the fetch are only the data — this step
is the view: the wearer browses folders + items on the
quad panel, opening folders through
`RegionConnect.fetchInventoryFolder` (step 13) and reading
the loaded contents off `VrInventory`.

- **The entry** — `app/linkpoint/quest/xr/VrInventoryPanel.kt`:
  `InventoryEntry` (a subfolder, or an item — folders open
  when tapped, items are read-only for now: wearing an item
  is a later M6 step, so a tap on an item does nothing
  instead of pretending to wear it) + `VrInventory
  .listedEntries(folderId)` (the subfolders first, sorted by
  name — `InventoryState.children` sorts — then the items,
  sorted by name — the fetch sorts them; an unloaded folder
  lists the subfolders the skeleton already knows and no
  items) + `VrInventory.folderTitle(folderId)` ("INVENTORY"
  for the root — the root folder itself is never in the
  skeleton, only its id — and for an unknown folder, the
  folder's own name below, "Folder" for a blank name).
  A folder row reads "NAME /" and draws bright; an item row
  reads "NAME (TYPE)" (the trunk's asset-type label) and
  draws dim, so an item never reads as openable.
- **The view** — `InventoryPanelState` (the open folder's
  title + entries + whether a fetch is in flight +
  whether login carried an inventory at all) +
  `InventoryPanelLayout` (the IM thread list's layout, shared
  by design — the same nine rows at 28 px pitch, the same
  BACK rect) + `renderInventoryPanelPixels`: the title
  (clipped to the panel, so a long folder name never draws
  off the edge), the rows, BACK, and the status line (red on
  error). The empty hints, in order: "NO INVENTORY" when
  login carried no inventory at all, "LOADING..." while a
  fetch for the folder is in flight, "EMPTY FOLDER" when the
  folder loaded with nothing in it.
- **The button** — the chat view's INVENTORY button
  (`ChatPanelItem.INVENTORY`): the top row is full (GROUPS /
  OFFERS / the centred title / FRIENDS / IMS), so it sits on
  the bottom row, left of DONE, the same size as DONE — no
  badge, there is nothing to count in an inventory. The
  sub-views (IM / group threads) hide it with the other
  chat-view buttons, and a tap on its rect while inside one
  does nothing, like the other four.
- **The activity** — `inventoryOpen` / `inventoryFolderId`
  (null is the root) / `inventoryStatus` / the pixel cache, the
  pixels provider reading the live inventory each frame (a
  fetch landing while the view is open fills the rows in at
  once), the click dispatch (a folder row opens that folder,
  an item row does nothing, BACK walks back up — to the
  parent folder from a subfolder, to the chat view from the
  root), and `openInventoryFolder(folderId)`: sets the open
  folder, clears the status, and fetches the folder's contents
  on the region scope when they are not loaded yet — the retry
  step 13 promised on open. A failed fetch says "COULD NOT
  LOAD" (only when the view still shows that folder — a fetch
  for a folder the wearer already left never writes on the new
  folder's view) and re-opening the folder retries. The view
  closes with the chat panel (DONE / Y) and on a fresh login,
  the open folder resetting to the root; the inventory itself
  is per-account and stands across region crossings.

## Step 13 — folder contents over FetchInventoryDescendents2

The skeleton is only the folders login sent — not what is in
them. This step fetches a folder's contents over the region's
FetchInventoryDescendents2 capability (already in the trunk's
`Caps.WANTED` list, so the seed fetch asks for it — no
explicit ask needed, unlike GetDisplayNames).

- **The fetch client** — `app/linkpoint/quest/session/InventoryFetch.kt`:
  `InventoryFetch` mirrors the flat viewer's
  `ViewerSession.fetchInventoryFolder` wire exactly, never
  re-derived: the request is one LLSD POST,
  `{"folders": [{"folder_id": …, "owner_id": <agent>,
  "fetch_folders": true, "fetch_items": true, "sort_order": 1}]}`,
  and the reply's `folders` array carries that folder's
  `categories` + `items` (the flat viewer's MockGrid answers
  exactly this shape at `/inv`). The parse follows the trunk's
  field-for-field: a category with no `category_id` is skipped,
  a missing `parent_id` reads as the entry's own folder, a
  missing name reads as `""`, a missing `type_default` as -1,
  a missing `version` as 0; an item with no `item_id` is
  skipped, a missing `parent_id` reads as the entry's own
  folder, a missing name / description reads as `""`, a missing
  `type` / `inv_type` as -1, a missing or zero `asset_id` as
  null; items sort by name, case-insensitively. `parseReply`
  never throws — a malformed reply yields fewer contents, never
  a crash. `fetch` throws `IOException` the trunk's way (a blank
  capability URL, or a non-2xx answer with the trunk's message)
  and returns null when the reply carries no entry for the asked
  folder, so the caller merges nothing and a later retry still
  fetches.
- **The merge** — `VrInventory.withContents(contents)`: the
  trunk's rule, wholesale — the subfolders join the skeleton
  keyed by id, the items replace the folder's contents (a
  re-fetch drops items the grid no longer lists), and the
  folder joins `InventoryState.loaded`. A fetched category
  whose id login already sent overwrites that folder's entry
  with the fetched one (same id, same folder).
- **The region connect** — `RegionConnect.inventoryCapability`
  (`FetchInventoryDescendents2` from the caps map, null until
  the caps land) + `fetchInventoryFolder(folderId)`: throws
  `IOException` when not CONNECTED, with no HTTP client, or
  when the region does not offer the capability; returns null
  when the reply carries no entry for the folder.
- **The activity** — `loadInventoryRoot(rc)`: after a
  successful region connect, one POST loads the root folder's
  contents so the top level is ready for the inventory view
  step; deeper folders load on demand when the view opens
  them. Best-effort and silent: no root, an already-loaded
  root, a caps map that never lands, a region without the
  capability, or a failed fetch all leave the skeleton standing
  and the view retries on open. The caps land on the connect
  scope's caps job just after `connect()` returns Connected, so
  the load waits for the caps map itself (bounded — 15 s): once
  the map stands, the answer is final, offered or not. The
  inventory is per-account, so a root loaded once stays loaded
  across region crossings; a fresh login replaces the inventory
  and loads its own root.

## What landed (step 12)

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

- Wearing items from the inventory view (tap an item to
  wear / attach it) — a later M6 step, not this one. The view
  deliberately leaves items read-only until then.
- First run on a Quest.
