# M6 parity — the inventory skeleton, step 12, folder contents, step 13, the inventory view, step 14, and wearing items from the view, step 15, and wearing clothing / body parts via the wearables flow, step 16, and the attachment-point picker, step 17, and detaching attachments worn before this login, step 18, and deleting inventory items from the view, step 38, and moving inventory items from the view, step 40, and renaming inventory items from the view, step 41, and creating a new inventory folder from the view, step 42, and renaming inventory folders from the view, step 43, and copying inventory items from the view, step 44, and giving inventory items to another resident from the view, step 45, and moving inventory folders from the view, step 346, and deleting inventory folders from the view, step 347, and creating inventory links from the view, step 348, and filtering the link destination picker, step 350

Landed Dec 5, 2026 (remote 8099ab12 for step 12; remote
bf0cd7a2 for step 13; remote 0b117959 for step 14; remote
9030934ffa82801ed3eed531c36496b0096b63d1 for step 15).
Step 16 landed Dec 6, 2026 (remote
ba74ae881e36c36a87cf66568af245e3adafb922). Step 17 landed Dec 6, 2026 (remote
d5f757c6bc2c67397b0e407559036b7d74ee43a6). Step 18 landed Dec 6, 2026 (remote
ca9d5346a18d1115db2e9b5c95a62f4d4b136671). Step 38 landed Dec 6, 2026 (remote
4769eadc6c4fc3af48dece88991a26f8dc5d07b7). Step 40 landed Dec 6, 2026 (remote
b8e0d7facd4835a07566b5494de2385fd407082a). Step 41 landed Dec 6, 2026 (remote
8f00c5b788b325be5d6b477819291971e68f6dda). Step 42 landed Dec 6, 2026 (remote f87cb17be7bbc6b6bdcaad261e8c7bb8d71c36f4). Step 43 landed Dec 6, 2026 (remote bb6afa3aa5d2ac2e717c382c5caf100ab971af42). Step 44 landed Dec 6, 2026 (remote 33bb4b340ac6bd02f9f3d0ea55c889bf849828dd). Step 45 landed Dec 6, 2026 (remote 97acfa323c4611275a880fcba564b4f49f0fb414). Steps 12 + 13 + 14 + 15 + 16 + 17 + 18
+ 38 + 40 + 41 + 42 + 43 + 44 + 45 host-verified by ProbeHarness sections 66 (11 checks) + 67
(17 checks) + 68 (13 checks) + 69 (14 checks) + 70 (15
checks) + 71 (16 checks) + 72 (16 checks, harness 1207 total) + 92
(12 checks, harness 1478 total) + 94 (19 checks, harness 1509 total) + 95
(17 checks, harness 1528 total) + 96 (14 checks, harness 1542 total) + 97
(12 checks, harness 1554 total) + 98 (15 checks, harness 1569 total) + 99
(16 checks, harness 1585 total).
Still UNVERIFIED-ON-DEVICE:
nothing here has run on a Quest.
Step 346 landed Dec 14, 2026 (remote ac8e08a01272c78cf9ed50c6416eea12cdfff99c).
Step 347 landed Dec 14, 2026 (remote df32ee7aa4231a8d6a0b9feddeb906ff32280e37).
Step 348 landed Dec 14, 2026 (remote b0117dd9a549bb9736184e42090e21802bcefd3c).
Step 350 landed Dec 14, 2026 (remote fceb5c4cfdc86f9709374cc512ee1c8f255ec72b).

## Step 365 — emptying the trash from the view

Step 365 landed Dec 15, 2026 (remote
44e358a3b5cde525f39cddfda927339ef88f6bd6).

Survey: 34 vendored `Messages` builders never
called by this shell by this run's count (32 by
step 364's count, helpers included differently);
`Messages.purgeInventoryDescendents`
(PurgeInventoryDescendents, Low 285) is the flat
viewer's Empty Trash — the wearer could delete
items and folders into the trash (steps 38/347)
and delete them one by one inside it, but could
not empty the trash itself. No new wire, no
trunk change, no SEAM entry. Autopilot
walk-to-sit stays deferred (movement failure
modes); parcelReclaim/deed/buy rejected
(unclear semantics); pickDelete has no pick
surface to attach to yet.

- **The slot** — inside the trash folder itself
  the NEW FOLDER slot reads EMPTY TRASH (same
  rect, band and footer unmoved); creating a
  folder inside the trash is not a thing the
  wearer needs, emptying it is. Outside the
  trash the slot is NEW FOLDER exactly as
  before, never both. Lit while armed.
- **Pure model** (`VrInventoryTrashPurge`) —
  only the skeleton's trash folder
  (`typeDefault == 14`) may ride; refusals in
  field order NO TRASH FOLDER / NOT IN TRASH /
  TRASH NOT LOADED YET (never armed blind) /
  TRASH ALREADY EMPTY; the arm carries the
  trash folder id, a stale arm over a left or
  changed trash refuses.
- **Two taps** — first arms (disarming the
  seven row arms, the radio gains an eighth),
  any other inventory tap disarms, second sends
  send-first through `RegionConnect.emptyTrash`
  (false not CONNECTED / no circuit); no
  optimistic local clear — the re-fetch after a
  successful send is the truth, and the status
  reads EMPTY TRASH SENT - GRID DECIDES, never
  EMPTIED. Fresh login clears the arm.
- Harness section 419, 12 checks, 4952 total.
  UNVERIFIED-ON-DEVICE.

## Step 350 — filtering the link destination picker

Step 348 left the link destination picker paging nine
rows a page with no FILTER band — the last picker on
the shared move-folder renderer without one, the
shared hit test leaving the band no-hit. This step is
that band, mirroring the copy picker's filter (step
227, docs/M6-COPY-FOLDER-FILTER.md) exactly. No wire,
no re-fetch.

- **The band** — wholly free here: the rows end at
  y 0.586 and PREV / BACK / NEXT hold the footer at
  y 0.7656, so FILTER holds the band full width
  (x 0.0469, w 0.9062, y 0.6641, h 0.0859), lit while
  a query stands, like every sibling picker.
- **The shared-renderer trap** — this picker's state,
  renderer and hit test (`MoveFolderPanelState` /
  `renderMoveFolderPanelPixels` /
  `MoveFolderPanelLayout.hitAt` / `MoveFolderHit`)
  are shared with the move, copy, task move/copy,
  notice-attachment and picture pickers. So the
  filter rides the step-226 gate:
  `MoveFolderPanelState.showFilter` defaults off and
  the link picker now sets it like every other mode —
  with the gate off the renderer draws no FILTER, no
  title counts and the mode's own empty text,
  whatever the query fields hold, so a mode that does
  not set it stays exact (harness-pinned). The shared
  hit test and hit type are untouched, and the link
  picker wraps them in its own
  `LinkFolderFilterPanelLayout` /
  `LinkFolderFilterHit`: its own FILTER rect is
  checked first and every other hit maps from the
  shared test, so the lists still can never drift and
  the band stays no-hit for every other picker. The
  harness pins that.
- **The model** — `VrInventoryLink.kt`:
  `linkFolderFilter(rows, query)` — blank is the
  identity, sorted order untouched; otherwise
  trimmed, case-insensitive substring of exactly what
  the row displays: the label — the name, with the
  parent riding a shared name ("NAME — in PARENT", so
  "in parent" narrows too) and the root reading
  "INVENTORY". The folder id is never a haystack.
  Whichever target listed the rows stands: an item
  target lists every folder (its own included — a
  link beside its target is legitimate) and a folder
  target excludes itself and its known descendants
  while keeping its parent, and filtering never
  resurrects an excluded destination.
  `linkFolderFilterTap` / `linkFolderFilterApply`
  (63 cap) / `linkFolderFilterStatus`
  (`FILTER "q": N OF M`), `linkFolderTitle`
  ("LINK TO (m/t) (p/n)" filtered — matches against
  the listed list, page after it; the step-348 shape
  kept unfiltered; the counts' longest realistic
  form, "(255/255) (29/29)", is 18 characters after
  "LINK TO", inside the title's 42-character clip at
  1024 wide).
- **The keyboard field** is `LINK_FOLDER_FILTER` —
  zero form rect, own draft + cursor, label FILTER.
  Prompt "TYPE FOLDER NAME".
- **The activity** — the filtered list drives page
  rows, page count, matched count and row dispatch
  (picking a folder resolves against the filtered
  page, still links into the picked folder id; NEXT
  walks the filtered pages; the page clamps against
  the live list and writes back), a second FILTER tap
  clears and a blank DONE clears the same way, page
  resets to 0 on apply/clear. The query clears on
  open, BACK out of the picker, the link, panel
  close, fresh login (both blocks) and every
  inventory path that closes the picker (all thirteen
  `linkFolderOpen = false` sites, through
  `clearLinkFolderFilter`), and STANDS across a
  refused link (the picker has no sub-visit — a row
  tap links and closes, a send with nowhere to go or
  a validation refusal leaves it open on the narrowed
  list). An empty match reads "NO MATCHES", never
  "NO FOLDERS YET", which stays the no-folders state
  — including a query standing over an emptied list
  (listed count 0), the shared renderer's count gate.
  No new wire, no trunk change, so no SEAM entry is
  owed.

Harness section 404 (`tools/ProbeHarnessLinkFolderFilter.kt`,
10 checks, 4777 total): filter matching (label /
parent riding the label, "in parent", the root's
"INVENTORY", blank identity, trimmed
case-insensitive, folder id never a haystack, order
kept); filtering the listed targets (an item
target's own folder kept, a folder target's excluded
subtree never resurrected, its parent matchable); tap
toggle + DONE apply (trimmed, blank-clears, 63 cap,
status words); full-width band clear of the rows and
the footer with FILTER hits across it and the gap
above it no hit, the shared hit test pinned
unchanged (band no-hit, footer and rows intact),
keyboard field zero rect and FILTER label; filtered
title counts, NO MATCHES distinct from NO FOLDERS
YET (emptied list included), FILTER lit vs unlit; the
other shared modes' pixels exact with the gate off
(gate on differing); filtered paging and row
resolution walking the matches (fourteen matches, two
pages filtered, three unfiltered, page clamp); a
filtered row linking into its own folder, the item's
own folder included; clearing restoring the whole
listed list; the band rect pinned to the siblings'.
UNVERIFIED-ON-DEVICE: nothing here has run on a Quest.

## Step 348 — creating inventory links from the view

The survey: of the step-345 outbound audit's never-called
builders, folder move/delete landed at steps 346/347 and
most of the rest are trunk-unused too (parcel/object
editing, classifieds, estate — checked against the base
and Android seeds this run: `setAlwaysRun`, `agentSit`,
`abortXfer`, `agentDataUpdateRequest`, `agentCachedTexture`,
`objectSelect`, `purgeInventoryDescendents`, `pickDelete`,
`classifiedDelete`, `parcelBuy` and `estateCovenantRequest`
have no trunk caller either). The remaining trunk-used
one is `Messages.linkInventoryItem` (Low 429): the base's
`ViewerSession.createInventoryLink` sends it over UDP
whenever AIS3 is absent, and this shell could wear links
(the COF's resolve) but never make one. (`avatarNotesUpdate`
and `uuidNameRequest` are also trunk-used; notes have no
profile surface here yet and name resolution rides other
paths — later steps, not this one.)

LINK latches the link arm — the band's sixth button,
right of GIVE, the five short verbs narrowed to make
room (RENAME, the longest, still fits whole) and NEW
FOLDER unmoved. A tap on an item or folder row picks it
up (" (LINK?)" on the row) and opens the destination
picker ("LINK TO", the move picker's shape, nine rows a
page); a tap on a folder there sends the link. An item
that is already a link (asset type 24/25) is refused —
"ALREADY A LINK", a link to a pointer is not what the
wearer wants — and so is the root ("CANNOT LINK ROOT");
a protected system folder is NOT refused, because
linking writes nothing about the folder and a favourite
link to Trash or Textures is legitimate. The picker for
an item excludes nothing (a link beside its target is
legitimate, the copy rule); for a folder it excludes the
folder itself and its known descendants (a link inside
its own subtree would cycle browsing) but keeps its
current parent, where a link beside the folder is the
common case. Descendants are known exactly as far as
the shell's folder map reaches, the move picker's rule;
the grid arbitrates the rest. The seven arms are a
radio.

- **The wire (vendored trunk — nothing re-derived)**
  — `Messages.linkInventoryItem` (Low 429, reliable),
  in the trunk and unused by this shell until this
  step. The link shape is the base's
  `createInventoryLink`, field-for-field: an item
  target links with asset type 24 and the target's own
  inventory type; a folder target with asset type 25
  and inventory type 8; the name and description are
  the target's own. No SEAM divergence rides this
  step: the trunk already carries the builder.
- **The model** — `VrInventoryLink.kt`, pure Kotlin,
  the move/copy arms' shape: `InventoryLink` (armed +
  pending id + `LinkPendingKind.ITEM` / `FOLDER`),
  `tap` / `tapFolder` (disarmed is not a link tap;
  already-a-link / root refused with the arm and any
  standing pick intact; any other row re-targets),
  `linkItemTargets` / `linkFolderTargets`, and
  `validateItemLink` / `validateFolderLink` re-checking
  at send time, because a fetch landing while the
  picker stands can change what is known.
- **The connect** — `RegionConnect.createInventoryLink`
  (reliable LinkInventoryItem, false + nothing sent
  when not CONNECTED). No local echo: the link's new
  id comes from the grid, so the activity re-fetches
  the destination folder after a successful send and
  the merge lands the link under its real id — the
  copy arm's rule. A refused or unsent link leaves the
  picker open with the reason on its status line.
- **Honesty** — the status names the request
  ("LINKED <name> IN <folder>") the moment the send
  succeeds, the move/copy request-side wording; it
  never claims the grid accepted. The picker had no
  FILTER band yet (the shared hit test leaves the band
  no-hit) — landed at step 350, above.
  UNVERIFIED-ON-DEVICE: nothing here has run on a
  Quest. Harness section 402, 10 checks — 4757 total.

## Step 347 — deleting inventory folders from the view

The inventory view could delete items and move, rename
and create folders — but never delete a folder: clearing
out a dead branch of the tree meant leaving VR for the
flat viewer. This step is the folder delete, the delete
half of the gap the step-345 outbound survey named and
step 346 left standing. Deleting is destructive — the
grid drops the folder on `RemoveInventoryFolder` (Low
276), the folder mirror of the item delete's direct
`RemoveInventoryItem` — so the view never deletes on a
single tap: DELETE latches the delete arm; a tap on a
folder row then marks it pending instead of opening it
("TAP AGAIN TO DELETE <name>" on the status line, "
(DELETE?)" on the row itself); a second tap on the same
row confirms, and the activity sends. A tap on a
different row — item or folder — re-targets the pending
mark instead of deleting the first one. A protected
folder (a system folder, `typeDefault != -1`, Trash
included) or the inventory root is refused with the
reason on the status line, never marked pending — the
step-43 folder-rename protection, same words. What the
grid does with the folder's contents is the grid's word:
nothing here claims they are preserved or trashed, and
the status names only the folder's going.

- **The wire (vendored trunk — nothing re-derived)**
  — `Messages.removeInventoryFolder` (Low 276, reliable),
  in the trunk and unused by this shell until this
  step: agent + session + one block + folder id. No SEAM
  divergence rides this step: the trunk already carries
  the builder.
- **The model** — `VrInventoryDelete.kt` extended, the
  rename/move arms' shape: `InventoryDelete` gains
  `pendingKind` (`DeletePendingKind.ITEM` / `FOLDER`),
  `tapFolder` (disarmed is not a delete tap — the folder
  opens; protected / root refused, outranking a standing
  pending mark on that folder; the pending folder
  confirms on its second tap; any other folder becomes
  pending, re-targeting like an item tap), and
  `InventoryDeleteTap.Refused`. The kind rides every
  confirm check, so an item id can never confirm a
  folder delete or the reverse. `validateFolderDelete`
  re-checks protected / root at send time, because a
  fetch landing between the two taps can change what is
  known. `VrInventory.withoutFolder` is the local echo:
  the folder, every known descendant folder, the fetched
  items filed under any of them, and their `loaded`
  marks drop together — known exactly as far as the
  shell's folder map reaches (the skeleton plus every
  fetched folder); an unseen descendant has no local
  record to drop, and a parent re-fetch would not list
  the folder anyway. Unknown / root / protected change
  nothing, even if a caller skipped validation.
- **The connect** — `RegionConnect.removeInventoryFolder`
  (reliable RemoveInventoryFolder, false + nothing sent
  when not CONNECTED or with no circuit). Send-first,
  the step-38 delete rule: the local record drops only
  when the send returns true; a failed send keeps the
  folder and the pending mark, because the grid would
  still hold it.
- **The activity** — no new button: DELETE is the folder
  delete too ("DELETE ARMED — TAP AN ITEM OR FOLDER").
  The folder-row branch tries the rename tap, then the
  move tap, then the delete tap (the six arms are a
  radio — DELETE / MOVE / COPY / GIVE / RENAME / NEW
  FOLDER — so only one can be latched; the order is
  only a guard), and only a disarmed delete opens the
  folder as before, clearing the pending marks. A
  refusal or "NOT CONNECTED" leaves the pending mark
  standing with the reason on the status line; success
  drops the known subtree, takes any known item filed
  under it out of the worn / active / playing sets (the
  item delete's cleanup), clears the pending mark and
  names the delete ("DELETED <name>"). Every existing
  disarm site (the other arms, BACK, opening a folder,
  closing the view, a fresh login) already clears the
  delete arm, kind included.
- **The view** — a folder row pending a delete reads
  " (DELETE?)" after its name, the item mark's mirror,
  so the confirm stands visible on the row itself.

Harness section 401 (`tools/ProbeHarnessFolderDelete.kt`,
10 checks, 4747 total): the folder tap and kind
re-target, confirm on the second tap, protected/root
refusals with the pending mark standing, the kind never
cross-confirming, send-time validation, the local echo's
subtree drop and no-ops, arm clearing, the connect
send's exact bytes, the before-connect refusal, and the
builder's count byte.
UNVERIFIED-ON-DEVICE: nothing here has run on a Quest.

## Step 346 — moving inventory folders from the view

The inventory view could move items and create and
rename folders — but never move a folder: reorganising
the tree meant leaving VR for the flat viewer. This
step is the folder move, the move half of the gap the
step-345 outbound survey named (folder delete stays a
later step). Moving a folder is not destructive — the
grid reparents it, subtree and all, on
`MoveInventoryFolder` (Low 275) — so the view still
never moves on a single tap: MOVE latches the move
arm; a tap on a folder row then picks it up instead of
opening it and opens the destination picker — the item
move's picker, title, filter and paging unchanged; a
tap on a folder there sends the move. A protected
folder (a system folder, `typeDefault != -1`) or the
inventory root is refused with the reason on the
status line, never offered the picker — the step-43
folder-rename protection, same words.

- **The wire (vendored trunk — nothing re-derived)**
  — `Messages.moveInventoryFolder` (Low 275, reliable),
  in the trunk and unused by this shell until this
  step: agent + session + Stamp true + one block +
  folder id + new parent id. No SEAM divergence rides
  this step: the trunk already carries the builder.
- **The model** — `VrInventoryMove.kt` extended, the
  rename arm's step-43 shape: `InventoryMove` gains
  `pendingKind` (`MovePendingKind.ITEM` / `FOLDER`),
  `tapFolder` (disarmed is not a move tap — the folder
  opens; protected / root refused; any other folder
  picked, re-targeting like an item tap), and
  `InventoryMoveTap.Refused`. `moveFolderTargets`
  lists the destinations: every known folder and the
  root, sorted and disambiguated like `moveFolders`,
  minus the folder itself, its current parent (a no-op
  the wearer cannot tell from a move) and every known
  descendant — a move into its own subtree would cycle
  the tree. Descendants are known exactly as far as
  the shell's folder map reaches (the skeleton plus
  every fetched folder, each carrying its parent, the
  chain walked cycle-safely by
  `InventoryState.isInSubtree`); a chain that breaks at
  a folder the shell has never seen cannot be proven
  acyclic here, so that destination stays listed and
  the grid arbitrates. `validateFolderMove` re-checks
  at send time (protected / root / itself / descendant
  / current parent), because a fetch landing while the
  picker stands can change what is known.
  `folderPickerRows` gains a set-exclusion overload so
  the three exclusions ride the one shared row builder.
  `VrInventory.withMovedFolder` is the local echo:
  reparent only, subtree and `loaded` standing, and
  unknown / same-parent / itself / descendant change
  nothing — the local record never cycles even if a
  caller skipped validation.
- **The connect** — `RegionConnect.moveInventoryFolder`
  (reliable MoveInventoryFolder, false + nothing sent
  when not CONNECTED or with no circuit). Send-first,
  the step-38 delete rule: the local record moves only
  when the send returns true; a failed send keeps the
  folder where it was, because the grid would still
  hold it there.
- **The activity** — no new button, no new picker:
  MOVE is the folder move too ("MOVE ARMED — TAP AN
  ITEM OR FOLDER"). The folder-row branch tries the
  rename tap, then the move tap (the six arms are a
  radio — DELETE / MOVE / COPY / GIVE / RENAME / NEW
  FOLDER — so only one can be latched; the order is
  only a guard), and only a disarmed move opens the
  folder as before, clearing the pending marks. One
  `moveDestinationRows` helper feeds the picker pixels,
  NEXT paging, the row tap and the filter DONE, so the
  four can never list different destinations for the
  same pick; a folder pick's row tap dispatches to
  `moveInventoryFolder`, an item pick's to
  `moveInventoryItem` as before. A refusal or
  "NOT CONNECTED" leaves the picker open with the
  reason on its status line; success clears the pick,
  closes the picker and names the move ("MOVED <name>
  TO <folder>") on the inventory status line. Every
  existing disarm site (the other arms, BACK, opening
  a folder, closing the view, a fresh login) already
  clears the move arm, kind included.
- **The view** — a folder row picked for a move reads
  " (MOVE?)" after its name, the item mark's mirror,
  so the pick stands visible when BACK returns from
  the picker. The picker is unchanged: "MOVE TO", nine
  rows a page, FILTER, PREV / BACK / NEXT.

Harness section 400 (`tools/ProbeHarnessFolderMove.kt`,
10 checks, 4737 total): the folder tap and kind
re-target, protected/root refusals, destination
exclusions (itself / parent / descendants, root
offered when the parent is elsewhere, unknown folder),
send-time validation, the local echo's no-ops, arm
clearing, the connect send's exact bytes, the
before-connect refusal, and the builder's Stamp byte.
UNVERIFIED-ON-DEVICE: nothing here has run on a Quest.

## Step 45 — giving inventory items to another resident from the view

The inventory view could move, rename, copy and delete
items and create and rename folders — but never give one
away: handing a texture or a gesture to the resident
standing next to you meant leaving VR for the flat
viewer. This step is the item give. Giving is not
destructive in the shell's hands: the offer is an offer —
the recipient accepts or declines it in their own viewer,
and the grid decides the transfer — but the give is still
a two-tap act, never a single tap: GIVE latches the give
arm; a tap on an item row picks it up and opens the
recipient picker — the nearby residents, nearest first,
the move picker's shape with a "GIVE TO" title; a tap on
a resident there sends the gift. The flat viewer has no
give UI of its own — this is new UX, not a port — but the
wire is the grid's own inventory-offer shape, so the
recipient's viewer shows the gift exactly like one sent
from any viewer.

- **The wire (vendored trunk — nothing re-derived)**
  — an ImprovedInstantMessage, dialog 4
  (`ImDialog.INVENTORY_OFFERED`), to the recipient,
  carrying the item's name as the text and `[S8
  assetType][UUID itemId]` as the binary bucket — the
  trunk's `Messages.encodeInventoryOfferBucket`, the same
  bucket the incoming-offer log parses
  (`Messages.parseInventoryOfferBucket`), over the
  trunk's `Messages.instantMessage` (Low 254, reliable).
  The session id is the deterministic
  `imSessionId(agentId, toId)` the builder supplies by
  default — the same session the recipient's answer rides
  back on, so the simulator can match the answer to this
  offer. No SEAM divergence rides this step: the trunk
  already carries the builder and the bucket encoder.
- **The model** — new
  `app/linkpoint/quest/xr/VrInventoryGive.kt`:
  `InventoryGive` (armed + pendingId — the copy arm's
  shape: toggleArmed / disarm / clearPending / tap) +
  `InventoryGiveTap` (NotArmed / Picked) +
  `GiveRecipientRow` (agentId + label — the id is the
  address, the label only ever a display) +
  `giveRecipients` (the presence's residents, nearest
  first — the presence already sorts that way and
  already excludes our own avatar — each row "NAME (N
  m)" in whole metres, an unresolved name reading
  "Resident" until the lookup answers, never a UUID
  fragment dressed up as a name; an empty or null
  presence lists nobody) + `InventoryGiveSend` (the
  item + the recipient, `toOutgoing` building the dialog-4
  message). No local echo: the give takes no `withGiven`
  — a copyable item stays and a no-copy one leaves, and
  only the grid knows which — so the shell never removes
  the item on send. The worn / active / playing sets are
  not touched either: a copyable worn item stays worn,
  a no-copy one leaves with its row when the refetch
  lands, and a stale mark on a row that no longer exists
  is invisible.
- **The connect** — `RegionConnect.giveInventoryItem`
  (reliable ImprovedInstantMessage dialog 4, false +
  nothing sent when not CONNECTED or with no circuit —
  carrying the item, the recipient's id and our display
  name). The caller owns the local record — and like a
  copy, the local record takes no echo: the offer is an
  offer, the grid decides the transfer, and a copyable
  item stays while a no-copy one leaves — so the caller
  re-fetches the item's folder after a successful send
  instead of guessing which.
- **The activity** — the give arm rides the
  `inventoryGive` loop-thread var, and the six arms are
  a radio now: arming GIVE disarms DELETE, MOVE, COPY,
  RENAME and NEW FOLDER, and arming any of those disarms
  GIVE — so a row tap is never both a give and something
  else. The item-row tap chain tries the give tap after
  the rename tap and before the copy tap (the arms are a
  radio, so only one can be latched — the order is only a
  guard); a picked item opens the recipient picker
  ("PICK WHO GETS IT"). The picker branch mirrors the
  folder pickers' (the move picker's layout and hit test
  — a FolderRow index reads as a recipient row index —
  PREV / NEXT / BACK), dispatching a resident row to
  `giveInventoryItem`. The give helper is the copy
  helper's twin (send-first; "NOT CONNECTED" leaves the
  picker open so the wearer retries from the same row;
  "GAVE <name> TO <recipient>" on success, the picked
  mark clearing and the picker closing with it) plus the
  copy step's `refetchInventoryFolder` on the item's own
  folder — a fetch that runs even when the folder is
  already loaded, so the merge lands the truth when the
  reply arrives. A fetch whose reply predates the grid
  processing the gift simply lands the old list; the item
  leaves on the next open. Every disarm site (the five
  other arms, BACK, opening a folder, closing the view,
  a fresh login) clears the give arm and closes the
  recipient picker with the folder pickers'.
- **The view** — the band holds five arms now: RENAME /
  MOVE / COPY / GIVE / NEW FOLDER. The four short verbs
  share one width (0.1661) and NEW FOLDER keeps its own
  (0.2188) so its ten-character label still fits — the
  short verbs shifted sideways to make room, keeping
  their order, and NEW FOLDER does not move at all; the
  bottom row is untouched. GIVE draws teal in the band,
  lit while armed. A picked item's row reads " (GIVE?)"
  after its name, the copy mark's mirror. The picker
  reuses the move picker's layout and hit test — the same
  nine rows a page, the same PREV / BACK / NEXT footer —
  with its own state + renderer for resident rows, titled
  "GIVE TO" (with the page when there is more than one),
  and an empty region reads "NO RESIDENTS NEARBY".

## Step 44 — copying inventory items from the view

The inventory view could move, rename and delete items
and create and rename folders — but never copy an item: a
second copy of a texture or a gesture meant leaving VR
for the flat viewer. This step is the item copy. Copying
an item is not destructive — the grid duplicates the item
on `CopyInventoryItem` (Low 269) — but the copy is a new
item with a new id the shell only learns from the grid,
so the view still never copies on a single tap: COPY
latches the copy arm; a tap on an item row picks it up
and opens the folder picker — the move picker's shape
with a "COPY TO" title; a tap on a folder there sends
the copy. The copy keeps the item's name (no rename rides
the message), and the destination folder is re-fetched
after a successful send so the copy lands under its real
id.

- **The wire (linkpoint-base port — docs/SEAM.md)**
  — `Msg.CopyInventoryItem` (Low 269) +
  `Messages.copyInventoryItem`, ported field-for-field
  from linkpoint-base: agent + session + one
  InventoryData block + CallbackID 0 (no async-response
  correlation) + old agent id + old item id + new folder
  id + new name (variable-length; empty here, so the copy
  keeps the item's name). The template agrees
  field-for-field and the base's builder writes the same
  bytes — verified against both, and against the base's
  `InventoryMessagesTest.copyInventoryItemCarriesOldAndNew`
  golden shape (count 1, CallbackID 0, the old ids, the
  folder, the name, nothing left). The android trunk
  carries no 269 id and no builder, so both are a SEAM
  divergence until a trunk re-vendor brings them in. The
  copy is the flat viewer's own route: the base's
  `UdpInventoryDataSource.copyItem` sends exactly this
  message, and the flat viewer's `InventoryRepository`
  always copies over UDP — so the copy stands on the flat
  viewer too and across logins. The shell has no AIS3
  client, so this is UDP-only. (Low 269, zerocoded in the
  template.)
- **The model** — new
  `app/linkpoint/quest/xr/VrInventoryCopy.kt`:
  `InventoryCopy` (armed + pendingId — the move arm's
  shape: toggleArmed / disarm / clearPending / tap) +
  `InventoryCopyTap` (NotArmed / Picked). `copyFolders`
  lists every folder the shell knows, sorted by name —
  including the item's own folder, because a copy there
  is a legitimate duplicate with a new id, where the move
  picker drops it as a no-op — so the function takes no
  item id: nothing is ever excluded. The listing itself
  is shared with the move picker now:
  `folderPickerRows(inventory, excludeFolderId)` in
  `VrInventoryMove.kt`, with `moveFolders` delegating with
  the item's own folder excluded and `copyFolders`
  delegating with null — the move list is unchanged
  (harness section 94 re-checks it, and section 98
  re-checks the exclusion). A folder name shared by two
  folders reads with its parent's name ("NAME — in
  PARENT"); the root reads as "INVENTORY"; a blank name
  as "Folder". No local echo: `VrInventory` gains no
  `withCopied` — the copy's new id comes from the grid,
  and the shell never invents one.
- **The connect** — `RegionConnect.copyInventoryItem`
  (reliable `CopyInventoryItem`, false + nothing sent
  when not CONNECTED or with no circuit — carrying our
  own agent id as the old agent id, the item's id and the
  destination folder's id, the new name empty). The
  caller owns the local record — and unlike a move, the
  local record takes no echo: the copy's new id comes
  from the grid, so the caller re-fetches the destination
  folder after a successful send instead of inventing an
  id.
- **The activity** — the copy arm rides the
  `inventoryCopy` loop-thread var, and the arms are a
  radio: arming COPY disarms DELETE, MOVE, RENAME and NEW
  FOLDER, and arming any of those disarms COPY — so a row
  tap is never both a copy and something else. (Five-way
  at this step; six-way since step 45, with GIVE.)
  The item-row tap chain tries the copy tap after the
  rename tap and before the move tap (the arms are a
  radio, so only one can be latched — the order is only a
  guard); a picked item opens the copy-folder picker
  ("PICK THE DESTINATION FOLDER"). The picker branch
  mirrors the move picker's (same layout and hit test,
  PREV / NEXT / BACK), dispatching a folder row to
  `copyInventoryItem`. The copy helper is the move
  helper's twin (send-first; "NOT CONNECTED" leaves the
  picker open so the wearer retries from the same row;
  "COPIED <name> TO <folder>" on success, the picked
  mark clearing and the picker closing with it) plus
  `refetchInventoryFolder`: a fetch that runs even when
  the folder is already loaded — `openInventoryFolder`
  returns early for a loaded folder, so the copy path has
  its own fetch — and the wholesale merge lands the copy
  under its real id when the reply arrives. A fetch whose
  reply predates the grid processing the copy simply
  lands the old list; the copy appears on the next open.
  Every disarm site (the four other arms, BACK, opening
  a folder, closing the view, a fresh login) clears the
  copy arm and closes the copy picker with the move
  picker's.
- **The view** — the band held four arms at this step:
  RENAME / MOVE / COPY / NEW FOLDER. The three existing
  buttons shifted sideways to make room (each 0.2188 wide
  on 0.0234 gaps — "NEW FOLDER" still fits, ten
  characters at the value scale are 180 px of a 224 px
  button), keeping their order; the bottom row is
  untouched. Step 45 re-laid the band to five arms
  (RENAME / MOVE / COPY / GIVE / NEW FOLDER): the four
  short verbs share one width (0.1661) and NEW FOLDER
  keeps its own (0.2188), so the layout this paragraph
  describes is the step-44 one, not the current one.
  COPY draws teal in the band, lit while armed. A picked
  item's row reads " (COPY?)" after its name, the move
  mark's mirror. The picker reuses the move picker's
  shape — the same layout, the same hit test, the same
  nine rows a page — with the title "COPY TO" (the state
  carries the title now, defaulting to "MOVE TO"), and
  the item's own folder is a row in it.

## Step 43 — renaming inventory folders from the view

The inventory view could rename items and create folders —
but never rename a folder: a misnamed folder meant leaving
VR for the flat viewer. This step is the folder rename.
Renaming a folder is not destructive — the grid rewrites
the folder's name on `UpdateInventoryFolder` (Low 274) —
but the update writes the folder's whole record, parent and
type included, so the view still never renames on a single
tap: the step-41 RENAME arm, the same button, the same
keyboard, extended to folder rows. A tap on a folder row
while RENAME is latched opens the keyboard prefilled with
the folder's name instead of opening the folder; DONE
returns with the draft standing, and a tap on RENAME
applies it. A folder the grid protects — a system folder
(`typeDefault != -1`) or the inventory root — is refused
with the reason on the status line, never offered the
keyboard: the grid would reject the write, and a keyboard
that opens for a name that cannot change reads as broken.

- **The wire (vendored trunk — nothing re-derived)**
  — `Messages.updateInventoryFolder` (Low 274) was already
  in the vendored trunk (the step-41 pin — the harness pins
  the builder's bytes, so it is the trunk's own, not a
  port): agent + session + one FolderData block + folder id
  + parent id + type (one byte, -1 as 0xFF — the folder's
  own type, written back unchanged) + name
  (variable-length, truncated to 63). `Msg
  .UpdateInventoryFolder` (Low 274) is in the trunk's `Msg`
  enum the same way. The rename is the flat viewer's own
  route: the base's `UdpInventoryDataSource` sends exactly
  this message — one folder per call, its id, parent, type
  and new name — and the flat viewer's
  `InventoryRepository` falls back to it whenever the AIS
  capability is absent — so the folder stands renamed on
  the flat viewer too and across logins. The shell has no
  AIS3 client, so this is UDP-only. The template agrees
  field-for-field (FolderID, ParentID, Type S8, Name
  Variable 1), and the base's builder writes the same
  bytes — verified against both, so no SEAM entry is owed.
- **The model** — `app/linkpoint/quest/xr/VrInventoryRename.kt`,
  extended: `InventoryRename` gains the pending kind
  (`RenamePendingKind`: ITEM or FOLDER), so one arm names
  one target and a re-target from an item to a folder (or
  back) never renames the first one — the pending id plus
  its kind is one immutable value, and `clearPending` drops
  the kind back to ITEM with the id. `tapFolder` is the
  folder tap: disarmed is not a rename tap (the folder
  opens instead); a protected folder or the root is
  `InventoryRenameTap.Refused` with the reason
  (\"PROTECTED FOLDER\" / \"CANNOT RENAME ROOT\") and the
  arm stands with nothing pending; any other folder opens
  the keyboard for its id. `validateFolderRename` refuses
  a protected folder, the root, a blank draft (\"NAME
  CANNOT BE BLANK\") and a draft equal to the folder's
  current name (\"NAME UNCHANGED\") — both say why on the
  status line instead of sending a packet that does
  nothing. The draft never exceeds the viewer's
  63-character name cap (`RENAME_NAME_MAX_LENGTH` — the
  item rename takes the same): the activity trims it as it
  is typed, so the name the wearer sees is the name the
  grid gets — and the trunk builder truncates to 63 as
  well. `VrInventory.withRenamedFolder` renames one
  folder's local record, keeping its parent, type and
  version under the new name — it lists under its parent
  in name order like the fetch sorts them, so a rename can
  move the row — and an unknown id changes nothing.
- **The connect** — `RegionConnect.renameInventoryFolder`
  (reliable `UpdateInventoryFolder`, false + nothing sent
  when not CONNECTED or with no circuit — carrying the
  folder's id, its parent id, its type and the new name; a
  folder with no parent on record sends the zero UUID,
  which the grid reads as no parent). The caller owns the
  local record — and like an item rename, the local rename
  waits for this send: a failed send keeps the old name,
  because the grid would still hold it and a row that
  silently returns reads as broken. A re-fetch of the
  parent would rename it anyway (the trunk's wholesale
  rule), so the local rename is only the immediate echo of
  the send.
- **The activity** — the rename arm's `pendingKind` rides
  the existing `inventoryRename` loop-thread var, so every
  disarm site (DELETE / MOVE / NEW FOLDER arming, BACK,
  closing the view, a fresh login) already clears the
  folder pending with the item pending — no new state to
  forget. The folder-row branch in the click dispatch
  tries the rename tap first while the arm is latched: an
  openable folder opens the keyboard prefilled with its
  name (the RENAME field, the item path's prefill), a
  refused one names the reason on the status line, and the
  tap is consumed either way, so a rename attempt never
  opens the folder behind the wearer's back; disarmed, the
  folder opens as before. The RENAME branch applies by
  kind — a folder resolves from the inventory's folder map
  (\"FOLDER NO LONGER HERE\" when it is gone) and goes out
  through `renameInventoryFolder`; an item takes the
  step-41 path. The keyboard's DONE branch for the RENAME
  field resolves and validates by kind the same way, so
  the status names the rename to apply — or the refusal —
  before the wearer taps RENAME. `renameInventoryFolder`
  is the folder twin of `renameInventoryItem` (send-first;
  a refusal or \"NOT CONNECTED\" leaves the draft standing
  so the wearer retries from the same row; \"RENAMED
  <name>\" on success, the arm dropping with it). The arm
  status now reads \"RENAME ARMED — TAP AN ITEM OR
  FOLDER\".
- **The view** — no new button: RENAME is the folder
  rename too. A folder row pending a rename reads
  \" (RENAME?)\" after its name, the item mark's mirror, so
  the wearer sees which folder the draft belongs to.

## Step 42 — creating a new inventory folder from the view

The inventory view could wear, detach, play, activate,
delete, move and rename — but never organise anything: a
new folder for a haul meant leaving VR for the flat
viewer. This step is the create. Creating a folder is not
destructive — the grid creates it on `CreateInventoryFolder`
(Low 273) — but the folder is born under the open folder
with a name the wearer typed, so the view still never
creates on a single tap: NEW FOLDER latches an arm and
opens the VR keyboard for the name, DONE returns with the
draft standing, and a tap on NEW FOLDER applies it.

- **The wire (vendored trunk — nothing re-derived)**
  — `Messages.createInventoryFolder` (Low 273) was already
  in the vendored trunk (blob `04e9dcd4…`, the step-41 pin —
  the local android-seed is simply at an older trunk head,
  and the harness pins the blob, so the builder is the
  trunk's own, not a port): agent + session + folder id +
  parent id + type (one byte, -1 as 0xFF — no system type)
  + name (variable-length, truncated to 63). `Msg
  .CreateInventoryFolder` (Low 273) is in the trunk's `Msg`
  enum the same way. The create is the flat viewer's own
  route: the base's `UdpInventoryDataSource.createFolder`
  sends exactly this message — generating the folder id
  client-side (`Uuid.random()`) and dispatching it — and
  the flat viewer's `InventoryRepository` falls back to it
  whenever the AIS capability is absent — so the folder
  stands on the flat viewer too and across logins. The
  shell has no AIS3 client, so this is UDP-only; AIS3
  assigns ids server-side instead, and the base would try
  it first.
- **The model** — `app/linkpoint/quest/xr/VrInventoryFolderCreate.kt`:
  `InventoryFolderCreate` is the arm (latched or not)
  with its transitions: NEW FOLDER toggles the arm, and
  closing the view or a fresh login disarms outright. The
  draft itself lives on the activity with the keyboard
  cursor (the rename draft's pattern), so the keyboard can
  type it while the arm says the view is creating.
  `validateNewFolderName` refuses a blank draft (\"NAME
  CANNOT BE BLANK\") and allows anything else — a name
  that duplicates a sibling folder's is NOT refused: the
  grid permits same-name folders, and inventing a refusal
  would lie about the grid. The draft never exceeds the
  viewer's 63-character name cap
  (`NEW_FOLDER_NAME_MAX_LENGTH` — the create builder takes
  63, and the rename takes the same): the activity trims it
  as it is typed, so the name the wearer sees is the name
  the grid gets — and the trunk builder truncates to 63 as
  well, so a long name can never overrun the packet either
  way. `VrInventory.withFolder` adds one folder to the
  local record, keyed by id — a duplicate id keeps the
  first entry, like `fromLogin` — so it lists under its
  parent in name order the moment it is added; the folder
  does NOT join `loaded`, so opening it fetches its
  contents on demand like any other folder; an unknown
  parent stores it all the same, and it appears when that
  parent opens.
- **The connect** — `RegionConnect.createInventoryFolder`
  (reliable `CreateInventoryFolder`, false + nothing sent
  when not CONNECTED or with no circuit). The caller owns
  the local record — and like a delete, the local folder
  waits for this send: a failed send creates nothing (and
  the draft standing, so the wearer retries from the same
  name), because the grid would still hold no folder and
  a row that appears then vanishes reads as broken. A
  re-fetch of the parent would list it anyway (the trunk's
  wholesale rule), so the local folder is only the
  immediate echo of the send.
- **The activity** — the `inventoryFolderCreate`
  loop-thread var (a fresh login disarms it — it names a
  folder from the old account's inventory — and the draft
  goes with it) + the `newFolderDraft` / `newFolderCursor`
  draft state (the rename draft's pattern, pure loop-thread
  state) + the pixels provider's new-folder arm in the
  inventory state + the keyboard provider's NEW_FOLDER
  value / cursor + the keyboard's DONE branch (with the
  draft standing, the status names the folder to create —
  \"CREATE FOLDER <name>\" — or the refusal when the draft
  cannot be sent) + the keyboard's NEW_FOLDER edit branch
  (the edit applies on the loop thread, trimmed to 63
  characters as it is typed) + the NEW FOLDER branch in
  the click dispatch (with the arm latched and a valid
  draft, the tap is the confirm and the folder goes out;
  with a blank draft it re-opens the keyboard, prefilled
  with the draft, so a blank name can be fixed in place;
  without the arm it latches it — arming NEW FOLDER
  disarms DELETE, MOVE and RENAME, and arming any of
  them disarms NEW FOLDER, so the four arms are one radio
  and a row tap is never both a create and a delete, a
  move or a rename) + the armed row branches (a folder
  opens and clears the draft — the arm stays latched, so
  a tap on NEW FOLDER re-opens the keyboard: the re-edit
  path — while an item row abandons the create, disarming
  it and clearing the draft, then proceeds as a wear /
  delete / move tap, so a standing draft can never fire
  later by surprise) + BACK (clears the draft, keeps the
  arm) + `createInventoryFolder` (send-first; a blank
  draft is refused with the reason, \"NO INVENTORY\" in
  red when login carried none, \"NOT CONNECTED\" in red on
  a failed send, \"CREATED <name>\" on the inventory status
  line on success, the arm dropping with it — the folder
  id is generated client-side at apply time, the same id
  riding the packet and the local echo, type -1 and
  version 0, the fetch's own default for an unknown
  version). `LoginFormField.NEW_FOLDER` joins the keyboard
  fields with a zero rect, the CHAT discipline — the
  keyboard opens on it from the inventory view, never from
  a form tap.
- **The view** — the NEW FOLDER button, the band between
  the rows and the bottom row, right of MOVE (the bottom
  row is full — MUTED / BACK / DELETE — and the band held
  RENAME and MOVE: NEW FOLDER takes the mirror of
  DELETE's slot, and the band is full now), the same size
  as BACK, teal, lit while armed. The button draws even
  when disarmed, so the wearer arms it to create, not only
  to check the arm.

## Step 41 — renaming inventory items from the view

The inventory view could wear, detach, play, activate,
delete and move — but never re-label anything: renaming a
mislabeled item meant leaving VR for the flat viewer.
This step is the rename. Renaming is not destructive —
the grid rewrites the item's name on `UpdateInventoryItem`
(Low 266) — but the update writes the item's WHOLE
record, permissions and sale info included, so the view
still never renames on a single tap: RENAME latches an
arm, a tap on an item row opens the VR keyboard prefilled
with the item's current name, DONE returns with the draft
standing, and a tap on RENAME applies it.

- **The wire (vendored trunk — ported from linkpoint-base)**
  — `Messages.updateInventoryItem` (Low 266) was NOT in the
  vendored trunk, so this step ports it field-for-field
  from linkpoint-base (`Messages.kt`, U-22): agent + session
  + message TransactionID (null — the viewer's transaction
  ids are set by upload flows, never by edits) + count +
  one block per item (item id + folder id + CallbackID 0 +
  creator / owner / group + the five permission masks +
  GroupOwned + the block's own TransactionID (null, the
  same reason) + asset type + inventory type + flags +
  sale type + sale price + name + description + creation
  date + CRC). The CRC is `itemCrc`, ported with it:
  LibreMetaverse's `InventoryManager.ItemCRC` — the UUID
  CRCs of asset / parent / item / creator / owner /
  group, the owner / next-owner / everyone / group masks,
  then flags, inventory type, asset type, creation date,
  sale price and the sale type times 0x07073096, all mod
  2^32 — pinned to linkpoint-base's golden value
  1469473303 (its `InventoryMessagesTest` fixture, ported
  with the same UUIDs). The name is NOT in the CRC: a
  rename writes the same CRC the item already carried.
  `Msg.UpdateInventoryItem` (Low 266) joins the trunk's
  `Msg` enum the same way `AgentWearablesUpdate` did in
  step 16 — the android trunk carries no 266 id, so the
  file diverges from the trunk pin by that one line until
  a trunk re-vendor brings it in (docs/SEAM.md). The
  rename is the flat viewer's own route: the base's
  `UdpInventoryDataSource.updateItem` sends exactly this
  message, and the flat viewer's `InventoryRepository`
  falls back to it whenever the AIS capability is absent
  — so the rename stands on the flat viewer too and
  across logins. The shell has no AIS3 client, so this
  is UDP-only; the base would try the AIS3 PATCH first.
- **The full record (vendored trunk — extended, fetch
  filled)** — the trunk's `InventoryItem` carried only
  the identity fields (id / parent / name / types /
  description / asset id / flags), so a rename would
  have written zeros back over the item's real
  permissions — linkpoint-base's own warning, that a
  fetch which dropped them would corrupt an item on
  rename. The model now carries the whole U-22 record
  (creator / owner / group ids, the five masks,
  GroupOwned, sale type / price, creation date), all
  defaulted, so every existing constructor call still
  compiles — a divergence from the trunk pin recorded
  in docs/SEAM.md — and `InventoryFetch.parseReply`
  fills them the base's `parseFetchedItem` way
  (`permissions` / `sale_info` / `flags` / `created_at`,
  with flags also read as a 4-byte big-endian binary and
  sale_type as its FOR_SALE_NAMES string in AIS3-shaped
  replies; a shape that is absent reads the same
  defaults the base uses). Only a fetched item can be
  renamed over UDP — the update writes the whole record,
  so an item that was never fetched has no honest packet,
  and the base throws instead of inventing one; the
  activity only offers rename on rows it shows, which
  are fetched.
- **The model** — `app/linkpoint/quest/xr/VrInventoryRename.kt`:
  `InventoryRename` is the arm (latched or not, and the
  pending item id, if any) with its transitions: RENAME
  toggles the arm and clears the pending mark, a tap
  while disarmed is not a rename tap, a tap on an item
  opens the keyboard for it, a tap on a different item
  re-targets instead of renaming the first one, BACK or
  opening a folder clears the pending mark (and the
  draft with it), and closing the view or a fresh login
  disarms outright. The pending item is by id, never by
  name: two items sharing a name are distinct renames.
  `validateRename` refuses a blank draft ("NAME CANNOT BE
  BLANK") and a draft equal to the item's current name
  ("NAME UNCHANGED" — a no-op write the grid would
  ignore), and allows anything else. The draft never
  exceeds the viewer's 63-character name cap
  (`RENAME_NAME_MAX_LENGTH` — the move builder takes 63,
  and the rename takes the same): the activity trims it
  as it is typed, so the name the wearer sees is the name
  the grid gets. `VrInventory.withRenamed` renames one
  item's local record, sorted by name like the fetch
  sorts them — a rename can move the row — and an unknown
  id changes nothing.
- **The connect** — `RegionConnect.renameInventoryItem`
  (reliable `UpdateInventoryItem`, false + nothing sent
  when not CONNECTED or with no circuit). The caller owns
  the local record — and like a delete, the local rename
  waits for this send: a failed send keeps the old name
  (and the draft standing, so the wearer retries from the
  same row), because the grid would still hold it and a
  row that silently returns reads as broken. A re-fetch
  of the folder would rename the item anyway (the trunk's
  wholesale rule), so the local rename is only the
  immediate echo of the send.
- **The activity** — the `inventoryRename` loop-thread var
  (a fresh login disarms it — it names an item from the
  old account's inventory — and the draft goes with it) +
  the `renameDraft` / `renameCursor` draft state (the chat
  draft's pattern, pure loop-thread state) + the pixels
  provider's rename arm in the inventory state + the
  keyboard provider's RENAME value / cursor + the
  keyboard's DONE branch (with the draft standing, the
  status names the rename to apply — "APPLY RENAME TO
  <name>" — or the refusal when the draft cannot be
  sent) + the keyboard's RENAME edit branch (the edit
  applies on the loop thread, trimmed to 63 characters
  as it is typed) + the RENAME branch in the click
  dispatch (with a pending item and a draft, the tap is
  the confirm and the rename goes out; without one it
  toggles the arm — arming RENAME disarms DELETE and
  MOVE, and arming either disarms RENAME, so the three
  arms are a radio and a row tap is never both a rename
  and a delete or a move) + the armed row branch (a
  folder opens and clears the draft; an item row opens
  the VR keyboard on the RENAME field, prefilled with
  that item's name — "TYPE THE NEW NAME" on the status
  line) + `renameInventoryItem` (send-first; a blank or
  unchanged draft is refused with the reason, "NOT
  CONNECTED" in red on a failed send, "RENAMED <name>"
  on the inventory status line on success, the arm
  dropping with it). `LoginFormField.RENAME` joins the
  keyboard fields with a zero rect, the CHAT discipline
  — the keyboard opens on it from the inventory view,
  never from a form tap.
- **The view** — the RENAME button, the band between the
  rows and the bottom row, left of MOVE (the bottom row
  is full — MUTED / BACK / DELETE — and the band held
  only MOVE: RENAME takes the mirror of MUTED's slot),
  the same size as BACK, teal, lit while armed; the
  pending row reads " (RENAME?)" after its name, so the
  rename the wearer is about to apply is visible on the
  row itself, not only on the status line. The button
  draws even when disarmed, so the wearer arms it to
  rename, not only to check the arm.

## Step 40 — moving inventory items from the view

The inventory view could wear, detach, play, activate and
delete — but never file anything away: moving a cluttered
item into its folder meant leaving VR for the flat viewer.
This step is the move. Moving is not destructive — the grid
reparents the item on `MoveInventoryItem` (Low 268) — so
the view still never moves on a single tap: MOVE latches
an arm, a tap on an item row picks it up, and a tap on a
folder in the picker that opens sends the move.

- **The wire (vendored trunk — one bool corrected)** —
  `Messages.moveInventoryItem` (Low 268) was already in
  the vendored trunk, carrying agent + session + Stamp +
  count 1 + the item id + the folder id + the new name
  (empty here — the move keeps the item's name, so a
  rename between the pick and the tap cannot move the
  wrong item). It is the flat viewer's own move route:
  the base's `UdpInventoryDataSource.moveItem` sends
  exactly this message, and the flat viewer's
  `InventoryRepository.moveItem` falls back to it
  whenever the AIS capability is absent — so the move
  stands on the flat viewer too and across logins. The
  trunk's builder sent Stamp=true; the template's own
  comment on the field ("should the server
  re-timestamp?"), linkpoint-base's port and
  LibreMetaverse's `InventoryManager.MoveItem` all send
  false — the server does not re-timestamp moved items —
  so this step corrects that one bool to false, a
  one-bool divergence from the android trunk pin recorded
  in docs/SEAM.md. The rename wire
  (`UpdateInventoryItem`, Low 266) is still unported and
  belongs to a rename step.
- **The model** — `app/linkpoint/quest/xr/VrInventoryMove.kt`:
  `InventoryMove` is the arm (latched or not, and the
  picked item id, if any) with its transitions: MOVE
  toggles the arm and clears the picked mark, a tap while
  disarmed is not a move tap, a tap on an item picks it
  up, a tap on a different item re-targets instead of
  moving the first one, BACK or opening a folder clears
  the picked mark, and closing the view or a fresh login
  disarms outright. The pick is by item id, never by
  name: two items sharing a name are distinct moves. The
  picker list is `moveFolders` — every folder the shell
  knows (the skeleton's plus every fetched one's, and the
  root as "INVENTORY"), sorted by name case-insensitively,
  never the item's own folder (a tap there would send a
  move to where the item already is), with a folder name
  shared by two folders disambiguated by its parent's
  name ("NAME — in PARENT") — paged at nine rows
  (`moveFolderPageCount` / `moveFolderPageRows`, clamped).
  `VrInventory.withMoved` moves one item's local record
  to another folder, sorted by name like the fetch sorts
  them — but only when the destination's contents were
  already fetched: an unfetched destination gains nothing
  here, so its list never reads as a partial one (the item
  shows there when the folder is fetched, which replaces
  the contents wholesale anyway); an unknown item, an
  unknown destination, or a move into the folder it
  already sits in changes nothing.
- **The connect** — `RegionConnect.moveInventoryItem`
  (reliable `MoveInventoryItem`, false + nothing sent
  when not CONNECTED or with no circuit). The caller owns
  the local record — and like a delete, the local move
  waits for this send: a failed send keeps the item where
  it was (and the picker open, so the wearer retries from
  the same row), because the grid would still hold it
  there and a row that silently returns reads as broken.
  A re-fetch of either folder would move the item anyway
  (the trunk's wholesale rule), so the local move is only
  the immediate echo of the send.
- **The activity** — the `inventoryMove` loop-thread var
  (a fresh login disarms it — it names an item from the
  old account's inventory — and closes the picker) +
  the `moveFolderOpen` / `moveFolderPage` / `moveFolderStatus`
  picker state + the pixels provider's picker branch (the
  rows read from the live inventory each frame, so a fetch
  landing while the view is open fills its rows at once)
  + the MOVE branch in the click dispatch (latch / drop,
  with the status reading "MOVE ARMED — TAP AN ITEM"
  while armed; arming MOVE disarms DELETE and vice versa
  — the two arms are a radio, so a row tap is never both
  a move and a delete) + the armed row branch (a folder
  opens and clears the picked mark; an item row picks it
  up — "PICK THE DESTINATION FOLDER" on the status line —
  and opens the picker; a disarmed tap wears as before)
  + the picker branch (a folder row moves, PREV / NEXT
  walk the pages, BACK returns to the inventory view with
  the pick standing) + `moveInventoryItem` (send-first;
  on success the item moves in the local record and the
  picker closes; "MOVED <name> TO <folder>" on the
  inventory status line, "NOT CONNECTED" in red on the
  picker's when the send fails).
- **The view** — the MOVE button, the band between the
  rows and the bottom row (the bottom row is full —
  MUTED / BACK / DELETE — and the band is empty in this
  view: the rows end at the thread area's bottom and the
  bottom row starts below it), centred, the same size as
  BACK, teal, lit while armed; the picked row reads
  " (MOVE?)" after its name, so the pick the wearer is
  about to complete is visible on the row itself, not
  only on the status line. The button draws even when
  disarmed, so the wearer arms it to move, not only to
  check the arm. The picker is the landmark picker's
  shape — title "MOVE TO" carrying the page past the
  first, nine bright folder rows, PREV / BACK / NEXT in
  the footer (dimmed past either end), "NO FOLDERS YET"
  when the inventory holds nothing to move into.

## Step 38 — deleting inventory items from the view

The inventory view could wear, detach, play and activate — but
never throw anything away: clearing clutter meant leaving VR
for the flat viewer. This step is the delete. Deleting is
destructive — the grid drops the item outright on
`RemoveInventoryItem` (Low 270) — so the view never deletes
on a single tap: DELETE latches an arm, a tap on an item row
marks it pending, and only a second tap on the same row
deletes it.

- **The wire (vendored trunk — nothing re-derived)** —
  `Messages.removeInventoryItem` (Low 270) was already in
  the vendored trunk, carrying agent + session + count 1 +
  the item id. It is the flat viewer's own delete route:
  the base's `UdpInventoryDataSource.deleteItem` sends
  exactly this message, and the flat viewer's
  `InventoryRepository.deleteItem` falls back to it
  whenever the AIS capability is absent — so the delete
  stands on the flat viewer too and across logins. No new
  wire was ported for this step; the rename wire
  (`UpdateInventoryItem`, Low 266) is still unported and
  belongs to a rename step, and the move wire
  (`MoveInventoryItem`, Low 268) to a move step.
- **The model** — `app/linkpoint/quest/xr/VrInventoryDelete.kt`:
  `InventoryDelete` is the arm (latched or not, and the
  pending item id, if any) with its transitions: DELETE
  toggles the arm and clears the pending mark, a tap while
  disarmed is not a delete tap, the first tap on an item
  marks it pending, the second tap on the same item
  confirms, a tap on a different item re-targets instead
  of confirming, BACK or opening a folder clears the
  pending mark, and closing the view or a fresh login
  disarms outright. The confirm is by item id, never by
  name: two items sharing a name are distinct deletes, and
  a rename between the two taps never deletes the wrong
  one. `VrInventory.withoutItem` drops one item from
  whichever folder list holds it (an unknown id changes
  nothing; the folder stays in `loaded` — an empty list is
  a fetched answer, not an unfetched one).
- **The connect** — `RegionConnect.removeInventoryItem`
  (reliable `RemoveInventoryItem`, false + nothing sent
  when not CONNECTED or with no circuit). The caller owns
  the local record — and unlike a mute, the local delete
  waits for this send: a failed send keeps the item (and
  the pending mark, so the wearer can retry), because the
  grid would still hold it and a row that silently returns
  reads as broken. A re-fetch of the folder would drop the
  item anyway (the trunk's wholesale rule), so the local
  drop is only the immediate echo of the send.
- **The activity** — the `inventoryDelete` loop-thread var
  (a fresh login disarms it — it names an item from the
  old account's inventory) + the pixels provider passing
  the arm and the pending id to the panel + the DELETE
  branch in the click dispatch (latch / drop, with the
  status reading "DELETE ARMED — TAP AN ITEM" while armed)
  + the armed row branch (a folder opens and clears the
  pending mark; an item row marks pending — "TAP AGAIN TO
  DELETE <name>" on the status line — or deletes on its
  confirming second tap; a disarmed tap wears as before)
  + `deleteInventoryItem` (send-first; on success the
  item drops from the folder's items and from every local
  set it can stand in — the worn attachments, the worn
  clothing, the outfit's pre-login attachments, the active
  gestures, the playing animations by asset id — so no row
  keeps marking a deleted item; the grid detaches a worn
  attachment as a side effect of deleting its item, which
  is why the worn sets drop here too; "DELETED <name>" on
  the status line, "NOT CONNECTED" in red when the send
  fails).
- **The view** — the DELETE button, bottom row right of
  BACK (the mirror of the MUTED button; the bottom row's
  right half was free), teal, lit while armed; the pending
  row reads " (DELETE?)" after its name, so the confirm
  the wearer is about to give is visible on the row
  itself, not only on the status line. The button draws
  even when disarmed, so the wearer arms it to delete, not
  only to check the arm.

## Step 37 note — the MUTED button (Dec 6, 2026)

The inventory view gained a MUTED button (M6 step 37,
docs/M6-MUTE-LIST.md): bottom-left of BACK, the chat
view's INVENTORY button's rect, badged with the muted
count while any object is muted ("MUTED (3)", capped
at 99+). It opens the mute-list view — the muted
objects, with unmute — a sub-view of the inventory
view; BACK from the list returns here. It draws even
at zero, so the wearer opens the list to check it is
empty. The chat view is full, so the mute list lives
here: the inventory view is already the wearer's
per-account-lists hub in VR. The button is the only
change this step makes to the inventory view itself —
the list, the detail and the unmute wire live in the
step-37 doc.

## Step 18 — detaching attachments worn before this login

Step 15 wore and detached only what this login rezzed:
the worn set was this login's record, because the
simulator never sends the inventory item id back — the
appearance echo carries the object id, never the item
id — so an attachment worn before this login showed
unworn and could not be detached from its row. This
step is the other half of that record: the item id comes
from the inventory instead, from the Current Outfit
Folder. A tap on a worn attachment now detaches it
whether this login rezzed it or the grid had it on
already — the row's " (WORN)" mark covers both, and the
tap detaches from the same row either way.

- **The research** — the base's ViewerSession doc names
  the route as "the item id from the inventory (invType
  17)". Checked against the viewer headers (the pyogp
  copy of llassettype.h / llfoldertype.h): no item
  inventory type 17 names a worn attachment — in the
  asset-type numbering the trunk uses, 17 is a WAV sound
  and a link is asset type 24; in the old folder-type
  numbering the base's own FT_ constants use
  (FT_LANDMARK 3, FT_ROOT_INVENTORY 8, FT_LOST_AND_FOUND
  16), 17 is the Attachments folder, which the login
  skeleton does not carry as a worn set. The route that
  yields worn item ids on the wire is the Current Outfit
  Folder: folder type 46 (FT_CURRENT_OUTFIT,
  Current_Outfit = 46 in the same header copy — a value
  the old numbering predates, so it stands beside the
  seed's older folder numbers rather than conflicting
  with them). It holds a link to everything worn, and a
  link's `asset_id` is the worn item's id. The detach
  itself needs only the item id (DetachAttachmentIntoInv
  carries agent + item id — no object id, no point), so
  no object→item join is needed for the tap: the wearer
  taps the worn item's own row, and the row IS the item.
- **The model** — `app/linkpoint/quest/xr/VrOutfit.kt`:
  `VrOutfit` is the worn attachments from before this
  login, as inventory item ids (`wornAttachmentIds`,
  `isWornAttachment` / `withoutWorn`); `fromContents`
  resolves one folder's contents — every link to an
  object (asset type 24, `inv_type` 6) contributes its
  target item id, and links to anything else, links with
  no target, and non-link items contribute nothing, never
  a guessed id. A re-fetch replaces the set wholesale
  (the trunk's merge rule), so a detached link drops out
  the next time the folder is fetched. Links to wearables
  are not recorded here — the wearables flow already
  knows that set from the grid.
- **The activity** — the `outfit` volatile (written once
  per login on the region scope by the COF fetch, and on
  the loop thread when a detach drops the id; a fresh
  login clears it, like the skeleton — the outfit belongs
  to the account, not the login) + `loadOutfit(rc)` (one
  FetchInventoryDescendents2 POST for the folder the
  skeleton names with `typeDefault == 46`, over the
  step-13 `fetchInventoryFolder`, after the root fetch,
  best-effort — no skeleton COF folder means no fetch,
  and a failed fetch leaves the outfit empty, so the worn
  rows stay this login's only) + the pixels provider's
  `wornItemIds` (now the union of the three worn sets:
  this login's rez, the wearables, the outfit) +
  `wearItem`'s ATTACHMENT branch (worn is `wear` OR
  `outfit` now; a successful detach clears the id from
  both, so the row unmarks the same frame). The COF fetch
  never merges into the inventory: its link rows must
  never appear in the view, where a tap would send the
  link's id as the item id. The worn item browses from
  its home folder, not from the COF — a dedicated WORN
  list is a later step, not this one.
- **The fixture** — the login fixture's skeleton now
  carries a third folder, Current Outfit (type 46), next
  to Calling Cards (type 2) and Trash (type 14), so the
  COF resolution is checked end to end from the login
  reply, not only from a built skeleton.

## Step 17 — the attachment-point picker

Step 15 wore every attachment at its default point (0 —
its last point, or the right hand when it has none), with
no way to choose where it went. This step is the choice:
the tap on an unworn attachable object opens the point
picker — the same quad panel, the same list layout, the
same laser + trigger-click pointer as the inventory list —
and the wearer picks the point. DEFAULT is the old one-tap
wear (point 0); the other 55 rows are the trunk's
attachment-point table by id, HUD points marked "(HUD)".
Tapping a point wears the item there and closes the picker
back to the inventory view; BACK closes it without
wearing. A tap on an attachment this login already rezzed
still detaches it straight from its inventory row — the
picker is only for wearing, never for taking off, so
moving an attachment is detach, tap again, pick the new
point.

- **The model** — `app/linkpoint/quest/xr
  /VrAttachmentPointPicker.kt`: `attachmentPointRows()` is
  DEFAULT first ("DEFAULT (LAST POINT)") then every point
  in `AttachmentPoint.ALL` by id, HUD points reading "NAME
  (HUD)"; `attachmentPointPageCount()` is 7 pages at the
  list layout's nine rows a page; `attachmentPointPageRows
  (page)` is the page's slice, the page clamped into range
  so a stale page never reads past the list;
  `attachmentPointDisplayName(pointId)` is "DEFAULT" for 0,
  the table's name for a known point, "POINT <id>" for one
  the table does not know — never a blank, never a guessed
  name. The table is the single source of truth: a point
  the table does not know never appears as a row.
- **The layout + renderer** — `AttachmentPickerLayout`
  reuses the IM thread list's layout (`ImPanelLayout`):
  the same nine rows at 28 px pitch, the same BACK rect —
  with PREV and NEXT flanking BACK in the same footer
  band — and its own hit type (`AttachmentPickerHit`:
  `PointRow` / `Prev` / `Next` / `Back`) so the activity's
  `when` reads as picker, not inventory.
  `renderAttachmentPickerPixels` draws the rows bright
  (every row wears when tapped), the title carrying the
  page ("POINT FOR <name> (2/7)") because the status line
  belongs to the wear result, and PREV / NEXT dimmed
  (`BUTTON_FILL_BUSY`, the offer view's dimmed-button
  idiom) past either end, so a button that does nothing
  says so before it is tapped.
- **The activity** — the `pointPickerItem` / `pointPicker
  Page` state (loop-thread only, a sub-view of the
  inventory view) + the pixel cache + `wearItem`'s
  ATTACHMENT branch: an unworn attachable object opens
  the picker instead of rezzing, a worn one still detaches
  from the same row. The click dispatch takes the picker's
  hits before the inventory list's — a point row wears
  through `wearItemAtPoint(item, point)` (the step-15
  `wearAttachment`, now at the picked point — no new wire
  rides this step), PREV / NEXT walk the pages (a no-op
  past either end), BACK closes it without wearing.
  `wearItemAtPoint` marks the worn record only after the
  send returns true (`VrWear.withWorn(item.id, point)` —
  the worn map already carried the point, so the picker
  fills it in without changing that shape), closes the
  picker, and names the point on the status line ("WEARING
  <name> @ CHEST", "WEARING <name> @ DEFAULT"); a send
  with nowhere to go says "NOT CONNECTED" (red) and leaves
  the picker open on the same point, so the wearer retries
  from there instead of losing it. The picker closes with
  the chat panel, on a fresh login, and when the inventory
  view walks back to the chat view — it names an item from
  the open inventory, so it never outlives the view.
- **The row mark** — unchanged from step 15: a worn item's
  row reads " (WORN)" after its name, still dim. The
  pixels provider's `wornItemIds` is still the union of the
  two worn sets, and the pixel cache keys on the picker
  state, so a page turn swaps the rows the same frame.

## The wire (vendored trunk — nothing re-derived)

No new wire code: `Messages.rezSingleAttachmentFromInv`
(Low 395) already took the point (step 15 sent it as 0,
the default); this step sends the picked point through
the same builder, and `RegionConnect.wearAttachment`
already carried the `attachmentPt` parameter — section 69
already checks it carries an explicit point. The
`AttachmentPoint` table is the vendored trunk's own
(`app/linkpoint/core/scene/AttachmentPoint.kt`, Lumiya
heritage — the same 56-point table the official viewer
carries, ids 31–38 the HUD points).

## Honesty rules (all harness-checked)

- The picker lists the trunk's table and nothing else: 56
  rows — DEFAULT + 55 points — in id order, every
  table point exactly once, HUD points marked "(HUD)".
  A point id the table does not know never appears as a
  row, and a wear at one is never offered.
- DEFAULT is point 0, the item's own default — never a
  guessed point (the base's ViewerSession.rezAttachment
  doc: 0 means the item's default point, its last point,
  or the right hand when it has none). Picking it is the
  old one-tap wear, byte for byte.
- The wear is marked only after the send returns true, at
  the picked point; a failed send leaves the row unmarked,
  says "NOT CONNECTED", and leaves the picker open on the
  same point. A re-wear at another point keeps one worn
  entry, at the new point.
- Moving an attachment is detach, tap again, pick the new
  point: the picker never detaches, and a tap on a worn
  attachment still detaches it straight from its row —
  the picker is only for wearing. (Whether a fresh
  RezSingleAttachmentFromInv moves an already-worn
  attachment is not asserted here — the sim's answer to
  that is untested on this VM, so the shell does not rely
  on it.)
- A page past either end clamps, never reads past the
  list; a disabled PREV / NEXT draws dimmed and taps to a
  no-op, never to a wrapped page.

## Step 16 — wearing clothing / body parts via the wearables flow

Step 15 left clothing and body parts saying "WEARABLES
LATER" — the wearables flow waited on the inbound
`AgentWearablesUpdate` parse the vendored trunk did not
have. This step is the flow: the parse lands (ported from
linkpoint-base), the grid's full worn set arrives on it, a
tap on a clothing / body-part row toggles that item in the
set and reports the whole set back with
`AgentIsNowWearing`, and the grid's echo replaces the set
wholesale — so the row's " (WORN)" mark follows the grid,
not the tap.

- **The parse (vendored trunk — a port from base, nothing
  re-derived)** — `Wire.kt` gains `Msg.AgentWearablesUpdate`
  (Low 382, between `AgentWearablesRequest` 381 and
  `AgentIsNowWearing` 383); `Messages.kt` gains
  `WearableEntry` (item id + asset id + wearable type, the
  base's shape), `Incoming.AgentWearablesUpdate` (agent id +
  serial + the entries) and its decode arm (agent id, then
  the session id read and not carried, serial as U32, count
  as U8, one entry per count — field-for-field from
  linkpoint-base's `Messages.kt`). The two files now
  diverge from the android trunk's pinned blobs by exactly
  this port (docs/SEAM.md records the new blob SHAs and
  why), until a trunk re-vendor brings the parse in. The
  send side was already vendored: `Messages
  .agentIsNowWearing` (Low 383, the full set as (item,
  wearable type) pairs, capped at 255 — the vendored
  builder takes what fits instead of the base's `require`,
  the same bytes either way).
- **The model** — `app/linkpoint/quest/xr/VrWearables.kt`:
  `VrWearables` is the clothing / body-part set as item id
  → wearable type code, with the serial of the update that
  set it (`apply` / `withWorn` / `withoutWorn` / `isWorn` /
  `typeFor` / `toSendList`). `apply` replaces the set
  wholesale on a newer serial and drops a serial that does
  not increase — the template's stated ordering, an
  out-of-order copy dropped — so an item missing from the
  latest update is unworn now, even if an earlier update
  wore it. The first update applies whatever its serial
  (the model starts at -1, below every real serial). The
  local toggles never touch the serial: they are the outfit
  the next send carries, and the echo that answers it
  carries the new serial. `toSendList` orders the full set
  by wearable type code, then item id, so the same outfit
  always sends the same bytes. `wearableTypeCodeOf(item)`
  reads the slot from the item's flags byte, but only when
  the asset type is clothing (5) or body part (13) — the
  trunk's `InventoryItem.wearableType` rule.
- **The connect** — `RegionConnect.onWearables` (the
  decoded update, as the circuit delivers it) + the dispatch
  arm beside `AgentGroupData` + `RegionConnect
  .sendWearables(wearables)` (a reliable AgentIsNowWearing
  carrying the full set — never a delta, as the template
  requires; `AgentWearablesUpdate` is NEVER sent from viewer
  to sim). `sendWearables` returns false — and sends
  nothing — when not CONNECTED or with no circuit, like the
  other sends. The connect already asked for the set: it
  sends `Messages.agentWearablesRequest` on
  movement-complete, so the grid's update arrives on login
  and on every change after, including the echo of our own
  send.
- **The activity** — the `wearables` volatile (written on
  the region scope when an update lands and on the loop
  thread when a tap toggles, read on the loop thread by the
  pixels provider), the `onWearables` registration (an
  update for another agent is not ours and is ignored; the
  status line re-renders), and `wearItem`'s WEARABLE branch:
  a tap on a clothing / body-part item with a known slot
  sends the full set with the item added — or removed, when
  it is already worn — through `sendWearables` ("WEARING
  <name>" / "REMOVED <name>"), an item with no known slot
  says "NO SLOT" (red, sending nothing — a guessed type
  would wear the item in the wrong slot), and a send with
  nowhere to go says "NOT CONNECTED" (red). The worn record
  is marked only after the send returns true, and the echo
  corrects it wholesale the same frame it lands. The view
  stays open — the row gains (or loses) its " (WORN)" mark
  on the next frame. The `wearables` volatile clears on a
  fresh login, next to `wear` — the grid re-sends the set
  in answer to the wearables request, so a stale outfit
  never stands while the new one is in flight. The pixels
  provider's `wornItemIds` is now the union of the two worn
  sets (`wear.worn.keys + wearables.worn.keys`), so a worn
  shirt marks exactly like a worn attachment.
- **The row mark** — unchanged from step 15: a worn item's
  row reads " (WORN)" after its name, still dim. The pixel
  cache keys on the state, so a wear flips the pixels the
  same frame — and so does the grid's echo, through the same
  state.

## The wire (vendored trunk — the base port)

The parse is the port: `Msg.AgentWearablesUpdate` (Low
382, Trusted, Zerocoded — message_template.msg) + the
`WearableEntry` / `Incoming.AgentWearablesUpdate` types +
the decode arm, all field-for-field from linkpoint-base
(`Messages.kt` — its `WearableEntry`, its
`Incoming.AgentWearablesUpdate`, its decode arm; its
`OwnAppearance` doc states the serial rule this step
follows). The send is the trunk's own
`Messages.agentIsNowWearing` (Low 383, reliable — AgentData
+ a U8 count + one (item id, wearable type) pair per entry).
The directions follow the template, per the base's
`OwnAppearance` doc: `AgentWearablesUpdate` is "NEVER from
viewer to sim" — the viewer-to-sim twin is
`AgentIsNowWearing` — and OpenSim's client stack agrees
(it receives `AgentIsNowWearing` and sends
`AgentWearablesUpdate`).

## Honesty rules (all harness-checked)

- The set is the grid's record, not this login's: unlike
  attachments — where the simulator never sends the item id
  back — the wearables update carries the item ids, so a
  fresh login re-learns the outfit from the update the
  connect's wearables request draws out. A fresh login
  still clears the model first, so a stale outfit never
  stands while the new one is in flight.
- A serial that does not increase is an out-of-order copy
  and is dropped: the standing set is returned unchanged,
  including on a re-delivery with the same serial. The
  update carries the full set, so an item missing from it
  is unworn now.
- The send carries the full set, never a delta — the same
  outfit always sends the same bytes (ordered by type code,
  then item id).
- An item with no known wearable slot never sends: it says
  "NO SLOT" — a guessed type would wear the item in the
  wrong slot. The slot comes from the item's flags byte via
  the trunk's `InventoryItem.wearableType` rule, only for
  asset types 5 / 13.
- The wear is marked only after the send returns true; a
  failed send leaves the row unmarked and says
  "NOT CONNECTED". The grid's echo replaces the set
  wholesale — the row mark follows the grid, not the tap.
- An update for another agent id is ignored — the model
  only ever holds our own outfit.
- A truncated `AgentWearablesUpdate` body reads as
  Unhandled, never a throw — the connect ignores it like
  any other undecodable message.

## Step 15 — wearing items from the inventory view

Step 14 left items read-only — a tap did nothing instead
of pretending to wear one. This step is the wear action:
a tap on an attachable object rezzes it at its default
point, and a tap on one this login already rezzed detaches
it back into inventory. Step 17 supersedes the first half:
the tap now opens the point picker, and DEFAULT on it is
this same default-point wear. Clothing and body parts are not
worn here — they ride the wearables flow, a later step —
and anything else unwearable says so on the status line.

- **The kind** — `app/linkpoint/quest/xr/VrWear.kt`:
  `wearKindOf(item)` reads the inventory type first — an
  object is an object whatever its asset type says (`invType
  == 6`, so a mesh object with asset type 49 is attachable
  too) — then the asset type for wearables (clothing 5 /
  body part 13, the trunk's `InventoryItem.wearableType`
  rule), and everything else is `OTHER`. An item whose fetch
  reply carried no inventory type (`-1`, the fetch's default
  for a missing `inv_type`) is never an attachment — a
  malformed reply never invents a wear action.
- **The worn set** — `VrWear` (same file): the attachments
  this login rezzed, as item id → the attachment point they
  were rezzed at (`withWorn` / `withoutWorn` / `isWorn` /
  `pointFor`; a re-wear keeps one entry, at the new point;
  detaching one never worn is a no-op). It is this login's
  record only: the simulator never sends the inventory item
  id back (the base's ViewerSession doc says the same — the
  appearance echo carries the object id, never the item id),
  so an attachment worn before this login shows unworn until
  it is re-worn. Step 18 supersedes this: the outfit record
  resolves pre-login worn attachments from the Current Outfit
  Folder, so they show worn and detach from their rows. A
  fresh login clears it, like the logs.
  The point rides along from the start (`DEFAULT_ATTACHMENT
  _POINT` = 0 — the item's default point: its last point,
  or the right hand when it has none, per the base's
  ViewerSession.rezAttachment doc) so an attachment-point
  picker is a later fill-in, not a reshape.
- **The sends** — `RegionConnect.wearAttachment(item,
  attachmentPt = 0)` (a reliable RezSingleAttachmentFromInv,
  Low 395, carrying the item id at the point — the trunk's
  `Messages.rezSingleAttachmentFromInv`, never re-derived)
  and `RegionConnect.detachAttachment(itemId)` (a reliable
  DetachAttachmentIntoInv, Low 397, by inventory item id —
  the id this login rezzed, because the simulator never
  sends it back). Both return false — and send nothing —
  when not CONNECTED or with no circuit, like the other
  sends. The caller owns the kind and the worn record: the
  activity marks the item only after the send returns true,
  so a send with nowhere to go never reads as worn.
- **The activity** — `wearItem(item)` on the loop thread
  (the same shape as `answerOffer` / `answerFriend`): an
  attachable object not worn this login rezzes ("WEARING
  <name>"), one worn this login detaches ("DETACHED
  <name>"), a clothing / body-part item says "WEARABLES
  LATER" and anything else unwearable says "NOT WEARABLE"
  (both refusals, red, sending nothing), and a send with
  nowhere to go says "NOT CONNECTED" (red). Step 17
  supersedes the rez half: the tap now opens the point
  picker, and picking DEFAULT is this same rez at point 0.
  The view stays open — the row gains (or loses) its
  " (WORN)" mark on the next frame, and the worn mesh
  follows through the existing WornMeshAttachments resolver
  (M3 mesh fetch) when the grid's appearance update lands
  — no new mesh code rides this step. The `wear` volatile
  clears on a fresh login, next to the inventory skeleton.
- **The row mark** — `InventoryPanelState.wornItemIds` (the
  ids this login rezzed, read off `wear` by the pixels
  provider each frame): a worn item's row reads " (WORN)"
  after its name, still dim — it is an item, not a folder —
  so the wearer sees what is on. The pixel cache keys on
  the state, so a wear flips the pixels the same frame.

## The wire (vendored trunk — nothing re-derived)

No new wire code: `Messages.rezSingleAttachmentFromInv`
(Low 395 — AgentData + item id + owner id + attachment
point + masks + name + description, reliable) and
`Messages.detachAttachmentIntoInv` (Low 397 — agent id +
item id, reliable) were already in the vendored trunk's
`Messages.kt`. The wearables flow was unwritten here: it
landed as step 16 above — the inbound `AgentWearablesUpdate`
parse ported from linkpoint-base into the vendored trunk,
with `Messages.agentIsNowWearing` (Low 383) carrying the
FULL worn set on a tap.

## Honesty rules (all harness-checked)

- An object is attachable by its inventory type, not its
  asset type: a mesh object (asset type 49) wears exactly
  like an object (asset type 6), because both carry
  `invType == 6`. The inventory type is checked before the
  asset type, so a malformed item claiming the object
  inventory type wears, and one claiming the object asset
  type with another inventory type does not.
- A missing inventory type never wears: the fetch defaults
  a missing `inv_type` to -1, and -1 is `OTHER`.
- The worn mark is this login's record plus the outfit's:
  an attachment worn before this login is marked too —
  step 18 resolves its item id from the Current Outfit
  Folder — and the shell never guesses an id it does not
  have.
- The wear is marked only after the send returns true; a
  failed send leaves the row unmarked and says
  "NOT CONNECTED".
- A tap on a clothing / body-part item never sent here: it
  said "WEARABLES LATER" — the wearables flow was a named
  later step, not a silent no-op. Step 16 supersedes this:
  the tap now wears through the flow.
- The status name is the item's own name, or its type label
  when blank — never a blank status.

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

- Wearing clothing / body parts from the inventory view —
  LANDED as step 16 above (Dec 6, 2026): the inbound
  `AgentWearablesUpdate` parse ported from linkpoint-base,
  the `VrWearables` model, the connect's `onWearables` +
  `sendWearables`, and the toggle tap.
- An attachment-point picker (wear at a chosen point
  instead of the item's default point 0) — LANDED as step
  17 above (Dec 6, 2026): the pure-Kotlin picker model
  (DEFAULT first, then every point in the trunk's 55-point
  table by id, HUD points marked, paged at nine rows) +
  the footer hit test (PREV / BACK / NEXT) + the picker
  renderer + the activity's wear at the picked point
  (the worn map already carried the point, so the picker
  fills it in).
- Detaching an attachment worn before this login — LANDED
  as step 18 above (Dec 6, 2026): the Current Outfit
  Folder's links resolve the worn item ids (the base's
  ViewerSession doc named the invType-17 route — the
  headers say no such item type names a worn attachment,
  and the COF at folder type 46 is the route that yields
  the ids), the outfit record marks the rows, and the tap
  detaches by the resolved item id.
- Deleting inventory items from the view — LANDED as step
  38 above (Dec 6, 2026): the pure-Kotlin delete arm
  (DELETE latches, first tap marks pending, second tap on
  the same row confirms, a different row re-targets) + the
  region connect's `removeInventoryItem` (reliable
  `RemoveInventoryItem`, Low 270 — the flat viewer's own
  delete route, already in the vendored trunk) + the
  activity's send-first delete (the local record drops
  only when the send returns true, from the folder's items
  and every worn / active / playing set) + the DELETE
  button bottom-right of BACK, lit while armed, with the
  pending row reading " (DELETE?)".
- Moving inventory items from the view — LANDED as step
  40 above (Dec 6, 2026): the pure-Kotlin move arm
  (MOVE latches, a tap on an item row picks it up, a tap
  on a folder in the picker sends the move) + the region
  connect's `moveInventoryItem` (reliable
  `MoveInventoryItem`, Low 268 — the flat viewer's own
  move route, with Stamp false per the template, the base
  port and LibreMetaverse) + the activity's send-first
  move (the local record moves only when the send returns
  true) + the MOVE button in the band between the rows
  and the bottom row, lit while armed, with the picked row
  reading " (MOVE?)" and the folder picker ("MOVE TO",
  nine rows a page).
- Renaming inventory items from the view — LANDED as step
  41 above (Dec 6, 2026): the pure-Kotlin rename arm
  (RENAME latches, a tap on an item row opens the VR
  keyboard prefilled with its name, DONE returns with the
  draft standing, a tap on RENAME applies it) + the
  region connect's `renameInventoryItem` (reliable
  `UpdateInventoryItem`, Low 266 — the flat viewer's own
  rename route, ported field-for-field from linkpoint-base
  with the golden CRC) + the fetch now carrying the full
  item record (permissions / sale info / flags / creation
  date) so the whole-record write returns the item
  unchanged apart from its name + the RENAME button in
  the band left of MOVE, lit while armed, with the
  pending row reading " (RENAME?)".
- Creating a new inventory folder from the view — LANDED as step
  42 above (Dec 6, 2026): the pure-Kotlin new-folder arm
  (NEW FOLDER latches, the VR keyboard takes the name, DONE
  returns with the draft standing, a tap on NEW FOLDER applies
  it) + the region connect's `createInventoryFolder` (reliable
  `CreateInventoryFolder`, Low 273 — the flat viewer's own
  create route, already in the vendored trunk) + the activity's
  send-first create (the local folder appears only when the send
  returns true, under the open folder, type -1, version 0) +
  the NEW FOLDER button in the band right of MOVE, lit while
  armed — and the DELETE/MOVE/RENAME/NEW FOLDER four-way radio
  (six-way since step 45, with GIVE).
- Renaming inventory folders from the view — LANDED as step
  43 above (Dec 6, 2026): the step-41 rename arm extended to
  folder rows (a tap on a folder row while RENAME is latched
  opens the VR keyboard prefilled with the folder's name,
  DONE returns with the draft standing, a tap on RENAME
  applies it) + the region connect's `renameInventoryFolder`
  (reliable `UpdateInventoryFolder`, Low 274 — the flat
  viewer's own folder-rename route, already in the vendored
  trunk, field-for-field with linkpoint-base's) + the
  activity's send-first rename (the local record takes the
  new name only when the send returns true) + a system
  folder or the inventory root refused, never offered the
  keyboard, with the pending folder row reading " (RENAME?)".
- Copying inventory items from the view — LANDED as step
  44 above (Dec 6, 2026): the pure-Kotlin copy arm
  (COPY latches, a tap on an item row picks it up, a tap
  on a folder in the picker sends the copy) + the region
  connect's `copyInventoryItem` (reliable
  `CopyInventoryItem`, Low 269 — the flat viewer's own
  copy route, ported field-for-field from linkpoint-base)
  + the activity's send-first copy (no local echo — the
  copy's new id comes from the grid, so the destination
  folder is re-fetched after a successful send) + the
  COPY button in the band right of MOVE, lit while armed,
  with the picked row reading " (COPY?)" and the folder
  picker ("COPY TO", the move picker's shape, nine rows a
  page) — and the DELETE/MOVE/COPY/RENAME/NEW FOLDER
  six-way radio.
- Giving inventory items to another resident from the view —
  LANDED as step 45 above (Dec 6, 2026): the pure-Kotlin give arm
  (GIVE latches, a tap on an item row picks it up, a tap on a
  resident in the picker sends the gift) + the region connect's
  `giveInventoryItem` (reliable ImprovedInstantMessage, dialog 4
  — the grid's own inventory-offer shape, the flat viewer having
  no give UI of its own) + the activity's send-first give (no
  local echo — only the grid knows whether the item stays or
  leaves, so the item's folder is re-fetched after a successful
  send) + the GIVE button in the band right of COPY, lit while
  armed, with the picked row reading " (GIVE?)" and the
  recipient picker ("GIVE TO", the move picker's shape, nine rows
  a page) — and the DELETE/MOVE/COPY/GIVE/RENAME/NEW FOLDER
  six-way radio.
- First run on a Quest.
