# M6, step 58 — take a group notice's attachment into inventory from VR (Dec 7, 2026)

Remote: 3b98d4f7cf4b5bc1ee3ae8fddee7a04763c6dee0 (tree 7698fdba62b13fa5af52e547c165ab3cea0136f1, parent abe10885072d44d114f25f673adc4a3fa5061569).

A notice's attachment, taken at last: the notice detail
(step 57) gains ACCEPT / DECLINE on the offer detail's
answer row, and an accept files the item into inventory
through the base's legacy type-folder rule. Still
UNVERIFIED-ON-DEVICE: first run on a Quest.

## The wire

One answer, the base's `respondToGroupNoticeAttachment`
shape (`ViewerSession`, U-24): the same reply shape as
an inventory offer, under the notice's own transaction
id — an ImprovedInstantMessage to the notice's group id,
on the notice's id as the IM session id, with an empty
message text:

- Accept: dialog 33 (`GROUP_NOTICE_INVENTORY_ACCEPTED`)
  with the destination folder's id as 16 raw bytes in
  the binary bucket (`Messages.uuidBytes`).
- Decline: dialog 34 (`GROUP_NOTICE_INVENTORY_DECLINED`)
  with an empty bucket.

The dialog arithmetic is the base's `offerResponseDialog`
rule (offer dialog + 1 on accept, + 2 on decline),
covering agent offers (4 → 5/6), task offers (9 → 10/11)
and notice attachments (32 → 33/34) — the vendored trunk
already carries both constants, and the `instantMessage`
builder is byte-identical to linkpoint-base's, so no SEAM
entry is owed.

The shell's `RegionConnect.answerNoticeAttachment`
mirrors `answerInventoryOffer`'s shape: false — and
nothing sent — when not CONNECTED or with no circuit,
and false on an accept with no destination (the bucket
would be invented). A decline carries no destination at
all, so a null one is fine there.

Dialogs 33/34 arriving from the grid — the receipts the
grid sends the wearer when a notice attachment is
accepted / declined — still go nowhere: the shell takes
no action on a receipt, and the flat viewer answers
those receipts in its own notice flow.

## The destination

The accept needs a folder, and the Quest shell carries
no Accept-In settings surface (the base's per-source /
per-sender overrides), so the whole resolution is the
base's legacy rule, `destinationFolderId` (`Offers.kt`),
field for field — `noticeAttachmentDestination`:

- The root's own child folder carrying the attachment's
  asset type as its `typeDefault` wins (the
  `LLFolderType::assetTypeToFolderType` identity mapping:
  an Object files into Objects, a Texture into Textures).
- Else any folder carrying that type.
- Else the inventory root itself.
- Null when the login reply carried no inventory root —
  the activity refuses the accept ("NO INVENTORY") instead
  of sending a bucket it invented.

An unknown asset type files into the root: there is no
type folder to prefer. The item's id is never invented
either: only the grid knows it, so after a successful
accept the activity re-fetches the destination folder
(the base's rule — `refetchInventoryFolder`, the step-44
helper) and the item joins the local model from the
reply.

## The model

`VrNoticeAttachment.kt` (pure Kotlin, no Android imports)
is the answer command (`NoticeAttachmentSend`, the
`OfferSend` shape) plus the destination resolution and
the status-line name (`noticeAttachmentDisplayName`: the
grid's attachment name when it has one, else the
asset-type label — never an invented name, never a UUID
fragment).

The store gains the answer (`VrGroupNotices
.answeredAttachments`, notice id → true taken / false
declined): an answer moves once — `withAttachmentAnswered`
is a no-op on an already-answered notice, and the
activity marks only after the send succeeds, so a failed
send never reads as answered and a second tap never
answers twice. The map clears with the store on a fresh
login.

## The view

The notice detail (`VrGroupNoticesPanel.kt`) gains the
offer detail's answer row: ACCEPT left half / DECLINE
right half at y 320..372, BACK centred under them at y
392..436 (`GroupNoticesDetailLayout`, the offer detail's
fractions verbatim). The buttons draw only when the
notice carries an attachment — a notice with none has
nothing to answer — teal while unanswered, dimmed
(`BUTTON_FILL_BUSY`) once answered, so an answered
attachment never reads as answerable. The detail's
header (SUBJECT, FROM, DATE, ATTACHMENT) plus the five
wrapped body lines still fit the nine-line area above
the row, so nothing moves.

The activity's `answerNoticeAttachment` is the offer
answer's shape: a tap on a notice with no attachment,
or one already answered, sends nothing (the tap was on
a dimmed button, or on no button at all); an accept
with no inventory says "NO INVENTORY" on the view's
status line; a send with nowhere to go says "NOT
CONNECTED", red. A sent answer marks the store at once
and writes "TAKEN <name>" / "DECLINED <name>" to the
status line, and an accept re-fetches the destination
folder.

## What is NOT here

Sending a group notice is not here: the grid's
`GroupNotice` send (the notice composer) is the flat
viewer's other half, not this one. The accept-notices
toggle (`SetGroupAcceptNotices`, Low 370 — whether a
group's notices reach the wearer at all) is separate
too, the step-56 doc's named piece. No resident-mute
filter touches notices (step 53's rule): a notice comes
from a group id, never a resident id.

## Verification

ProbeHarness section 112 (7 checks, harness 1777
total): the destination (the root's child folder wins
over any folder carrying the type, the root fallback,
null with no root, the root for an unknown type); the
wire (dialog 33 accept with the folder's 16 bytes in
the bucket, dialog 34 decline with an empty bucket, the
accept with no folder answering bucketless — all to the
group id, on the notice id, empty text, reliable); the
display name (the grid's name, the type label without
one, never a UUID); the store (an answer moves once, a
second mark keeps the first, clear drops it); the
renders (ACCEPT / DECLINE teal while unanswered, dimmed
once answered, absent without an attachment). The
section-111 detail hit check now pins ACCEPT at 0.26
and DECLINE at 0.74 on the answer row.

`hidden_files/verify.sh`: `VrNoticeAttachment.kt` added
to the PURE list.
