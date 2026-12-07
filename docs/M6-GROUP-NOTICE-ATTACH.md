# M6, step 62 — attach an inventory item to a group notice from VR (Dec 7, 2026)

Remote: 4b15688f1f894e8e2bda2cf06e875bec59262960 (tree 6c807e9636d872a105154589bc8767e9bc83435a, parent 431c234fa64a161c5b61fef41f06006ddafa18f5).

A group notice, with an attachment at last: the composer
gains an ATTACH band under the answer row, and ATTACH
opens the item picker — the move-folder picker's shape
(the same layout and hit test, the same nine rows a
page, only the verb changes) — over the open inventory
folder: a folder row opens that folder, fetching on
demand like the inventory view, and an item row attaches
that item and closes the picker back to the composer,
where the band reads "ATTACHED: <name>" with CLEAR
beside it. SEND then carries the picked item in the
bucket — the base's `{item_id, owner_id}` LLSD — so the
notice arrives with its attachment, and the list
re-fetch after the send still proves it landed. Still
UNVERIFIED-ON-DEVICE: first run on a Quest.

## The wire

No new wire, no new builder, no SEAM entry: the send is
the base's `ViewerSession.sendGroupNotice` shape with its
`attachmentItemId`, field-for-field, through the
already-vendored trunk `Messages.instantMessage` builder
(step 58 already rides it for dialogs 33/34) — one
reliable ImprovedInstantMessage to the group with dialog
32, the text packed as `subject + "|" + body` (both halves
trimmed), the session id the zero UUID, and the bucket
`Llsd.toXml(mapOf("item_id" to attachmentItemId,
"owner_id" to agentId))` when an attachment rides it
(the vendored `Llsd.toXml` writes UUIDs as `<uuid>`, so
this is the base's bytes, not a re-derivation) — an empty
bucket when none does, byte-identical to step 61's send.
`RegionConnect.sendGroupNotice` gains the optional
`attachmentItemId` (null by default) and returns false —
and sends nothing — on the same refusals as step 61 (not
CONNECTED, no circuit, a blank half).

## The model

`VrGroupNoticeAttachment.kt` (pure Kotlin, no Android
imports) is the attachment, the bucket, and the picker:

- `NoticeAttachment(itemId, itemName)` — the picked
  attachment: the id is what the bucket carries, the name
  is what the composer's band shows. The name is display
  only — the send never carries it.
- `noticeAttachmentBucket(itemId, ownerId)` — the base's
  bucket, nothing more.
- `noticeAttachmentRows(inventory, folderId)` — the
  picker's rows for the open folder: the folder's entries
  ([VrInventory.listedEntries] — subfolders first, then
  items, each sorted by name) as move-picker rows, so a
  folder reads "NAME /" and an item "NAME (TYPE)", the
  inventory view's own labels — the wearer tells a row
  that opens from a row that attaches before tapping it.
  An unloaded folder lists the subfolders the skeleton
  already knows and no items; an unknown folder lists
  nothing.
- `attachmentTap(inventory, folderId, rowId)` — one tap
  resolved against the live inventory: a folder id opens,
  an item id of the open folder attaches (with the
  inventory view's blank-name rule — a blank item name
  reads as its asset-type label, so the button never
  reads "ATTACHED: " with nothing after it), anything
  else is Unknown and the tap is spent, never a guess.
  The folder check wins: an id the inventory knows as a
  folder is a folder, even if an item somehow shared it.

The picker reuses the move-folder picker's state and
renderer ([MoveFolderPanelState] +
`renderMoveFolderPanelPixels`, title "ATTACH ITEM"): the
one change rides this step — the state gains `emptyText`
("NO FOLDERS YET" by default, "EMPTY FOLDER" for this
picker), so an empty folder reads as an empty folder,
not as nowhere to move to. The page count and slice are
the move picker's (`moveFolderPageCount` /
`moveFolderPageRows`), nine rows a page.

## The view

The composer's ATTACH band sits in the free band under
the answer row (y 384..436, the answer row's own height):
full width while no attachment is picked ("ATTACH
ITEM"), and split while one stands — "ATTACHED: <name>"
on the left two-thirds (tap to change it) and "CLEAR"
on the right third — the name clips to the button, never
off the panel. The preview is text only: the attachment
rides the bucket, not the text, so the button is the
only place it shows.

The picker opens over the composer (the list stays open
underneath both) at the inventory root, and BACK from it
returns to the composer with the attachment standing.
A folder row opens that folder — the page resets, an
unloaded folder fetches on demand with "LOADING..." on
the picker's status line and "COULD NOT LOAD" on a
failure, the inventory view's rule — and the rows are
read from the live inventory each frame, so a fetch
landing while it is open fills its rows at once. An
item row attaches it and closes the picker; the
composer's status clears with the pick. With no
inventory, or no root to open, ATTACH says "NO
INVENTORY" on the composer's status line instead of
opening an empty picker. CLEAR drops the attachment
with "ATTACHMENT REMOVED" on the composer's status
line, the draft standing.

The attachment stands across close and across Exit VR
with the drafts, like the notices view itself; it clears
on a fresh login, when the group leaves, and on a
successful send — a failed send keeps it, so the wearer
retries with the same attachment instead of picking it
again. The pick is by item id, never by name: two items
sharing a name are distinct attachments, and a rename
between the pick and the send never attaches the wrong
one — and if the item left the inventory between the
pick and the send, the grid's answer is the grid's, and
the shell reports the send, not the arrival.

## What is NOT here

Attaching more than one item to a notice: the grid's
bucket carries one `item_id`, and the composer carries
one pick — a second item replaces the first, never
joins it. Attaching a folder: only item rows attach, a
folder row always opens. The accept-notices toggle
(`SetGroupAcceptNotices`, Low 370 — whether a group's
notices reach the wearer at all) is still separate, the
step-56 doc's named piece.

## Verification

ProbeHarness section 116 (13 checks, harness 1826
total): the bucket (the `{item_id, owner_id}` LLSD
round-trips to exactly those two UUIDs); the picker rows
(folders first then items, in name order, with the
inventory view's labels, the ids riding the rows); the
empty rows (an unknown folder, or no inventory, lists
nothing); the tap resolution (a folder row opens, an
item row attaches with its name, a stale id is Unknown);
the blank name (an item with none reads as its
asset-type label); the paging (ten rows over two pages,
nine + one, the move picker's count and slice); the
composer hit test (ATTACH on the band, nothing in the
gaps around it; with an attachment, CLEAR on the right
third and ATTACH on the left, the wide band still
attaching without one); the composer render (ATTACH ITEM
with no attachment, ATTACHED + CLEAR with one, the
renders differing); the empty text (the move picker
renders its `emptyText`, and still "NO FOLDERS YET" by
default); the wire (a reliable ImprovedInstantMessage,
dialog 32, the zero session id, the packed text, the
bucket decoding to the item and owner ids, decoded
field-for-field with nothing left); the connect send
(through a real RegionConnect, and nothing before
connect or with a blank half); the picker constants
("ATTACH ITEM" / "EMPTY FOLDER").

`hidden_files/verify.sh`: `VrGroupNoticeAttachment.kt`
added to the PURE list.
