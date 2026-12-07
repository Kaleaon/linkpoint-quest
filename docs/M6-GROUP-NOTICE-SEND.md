# M6, step 61 — send a group notice from VR (Dec 7, 2026)

Remote: a929a2b30d1471a71a6e6e192253a945bf14433a (tree eaebaa9fe0be0594c398b9bd4ed054587d46f666, parent b9cff978d1ac75bd8d3b0e193b542280b2c1edba).

A group notice, sent from VR at last: the notices list
gains a COMPOSE button — full width in the free band
between the rows and the footer, the teleport view's
LURES / HISTORY shape — and COMPOSE opens the composer:
SUBJECT and MESSAGE as value boxes in the chat
composer's shape (the draft windowed to the cursor, with
the caret, "TAP TO TYPE" while empty), each opening the
VR keyboard on its own field (NOTICE_SUBJECT /
NOTICE_BODY), DONE returning to the composer with the
draft standing. Under the boxes the packed notice
previews as the grid will receive it — `subject|body`,
wrapped to three lines with "..." on the cut, the
detail's `noticeBodyLines` shape — so the wearer sees
the send before sending it. SEND sits beside BACK on the
offer detail's answer row: teal while the draft can send,
dimmed while the subject or the body is blank (a tap on a
dimmed SEND still says why — the refusal names the
missing half, never a silent nothing). Still
UNVERIFIED-ON-DEVICE: first run on a Quest.

## The wire

No new wire, no new builder, no SEAM entry: the send is
the base's `ViewerSession.sendGroupNotice` shape,
field-for-field, through the already-vendored trunk
`Messages.instantMessage` builder (step 58 already rides
it for dialogs 33/34) — one reliable
ImprovedInstantMessage to the group with dialog 32, the
text packed as `subject + "|" + body` (both halves
trimmed), the session id the zero UUID, and an empty
bucket: this step sends text only. The base never sets
`fromGroup` for the notice send — its call rides the
builder's defaults — so the shell does the same, and the
two agree byte-for-byte. `RegionConnect.sendGroupNotice`
(groupId, subject, body, fromName) returns false — and
sends nothing — when not CONNECTED, with no circuit, or
when the subject or the body is blank: a blank half
would pack a notice that reads as empty, and the base
trims both halves before packing, so whitespace-only is
blank.

## The model

`VrGroupNoticeSend.kt` (pure Kotlin, no Android imports)
is the refusal table and the packing, the pay model's
shape:

- `noticeSendText(subject, body)` — the wire's text,
  nothing more: `"${subject.trim()}|${body.trim()}"`.
- `noticeSendRefusal(subject, body)` — null when the
  draft can send; "NEEDS A SUBJECT" when the subject is
  blank (checked first, so a draft blank in both halves
  names the subject); "NEEDS A MESSAGE" when the body is
  blank.
- No length cap is invented here: the IM text is a str2
  (a U32 length), and no grid cap for a notice subject or
  body is on record — the draft grows as typed, windowed
  in the composer's boxes like the chat composer's draft.
- No attachment rides this step: the composer sends text
  only, and the bucket stays empty — picking an inventory
  item to attach is a named later chunk, not a silent
  default.

## The view

The composer (`VrGroupNoticeSendPanel.kt`) is a sub-view
of the notices view, like the membership view over the
group view: the list stays open underneath, and BACK
from the composer returns to it with the draft standing
(the chat draft's rule). The title names the group ("NEW
NOTICE - <group>"), truncated like the notices list's
title, so the wearer never posts to a group they cannot
name. The draft stands across close and across Exit VR,
like the notices view itself; it clears on a fresh
login, when its group leaves the membership, and on a
successful send.

The activity's `sendGroupNoticeFromComposer` validates
first (a blank draft answers with its refusal on the
composer's status line — not red, the draft is
unfinished, not wrong); a send with nowhere to go says
"NOT CONNECTED", red, and the composer stays open with
the draft standing. A sent notice closes the composer,
clears the drafts, and says "SENT — <subject>" on the
list's status line — and the list is re-fetched (the
`force` on `requestGroupNoticesFor`, the inventory
give's rule: only the grid knows the new id), so the new
notice joins it from the grid's reply. The grid's
dialog-32 push of our own notice joins the list the same
way, when it comes — whether the grid echoes our own
notice back to us is the grid's choice, and the re-fetch
covers either answer, so the wearer is never left
wondering whether the send landed. A refused post (no
permission to post to the group) likewise never appears
in the list: the list is the grid's answer, and the
"SENT" line names the send, not the arrival.

The composer opens the VR keyboard on NOTICE_SUBJECT /
NOTICE_BODY (new `LoginFormField` entries, zero rects,
the CHAT discipline); DONE returns to the composer with
the draft standing, with no validation on DONE — SEND
validates, like the chat SEND. The keyboard edits apply
on the loop thread with no cap, the RENAME / NEW FOLDER
shape without their 63-character trim.

## What is NOT here

Attaching an inventory item to the notice (the base's
`sendGroupNotice` takes an `attachmentItemId`, carried
in the bucket as the `{item_id, owner_id}` LLSD): the
composer sends text only, and the picker for the item is
a named later chunk. The accept-notices toggle
(`SetGroupAcceptNotices`, Low 370 — whether a group's
notices reach the wearer at all) is separate too, the
step-56 doc's named piece. Sending a notice to a group
the wearer is not a member of is impossible from here:
the composer only ever opens from a group on the
membership list.

## Verification

ProbeHarness section 115 (12 checks, harness 1813
total): the packing (trimmed halves, "|" between them);
the refusal table (blank subject first, blank body
second, whitespace-only blank, null when sendable); the
wire (a reliable ImprovedInstantMessage, dialog 32, the
zero session id, an empty bucket, fromGroup false, the
packed text, decoded field-for-field with nothing left);
the connect send (through a real RegionConnect, and
nothing before connect or with a blank half); the list
hit test (COMPOSE on its rect, nothing in the gaps
around it); the list render (COMPOSE teal in the free
band); the composer hit test (SUBJECT / MESSAGE / SEND /
BACK, nothing in the title, the preview, or below the
answer row); the composer render (SEND dimmed on a blank
draft — on a half draft too — teal when sendable, the
drafts in their boxes); the preview (the packed notice
dim, nothing for a blank draft); the title (named vs
unnamed differ); the preview cut (`noticeBodyLines` to
three lines, still five by default); the keyboard fields
(no form rect, labels SUBJECT / MESSAGE).

`hidden_files/verify.sh`: `VrGroupNoticeSend.kt` +
`VrGroupNoticeSendPanel.kt` added to the PURE list.
