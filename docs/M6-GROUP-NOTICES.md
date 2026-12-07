# M6, step 57 — group notices from VR (Dec 7, 2026)

Remote: f11c6ecbd289bcc0181429cbd85342418be94d2c (tree c0c90f79a38ca91da8e7e34a52c6ae2f721bdeef, parent f568e97e447de140a23fb55cffcf1802526e95ae).

A group's notices, from VR at last: the membership
detail's composer row splits into thirds — ACTIVATE /
NOTICES / LEAVE — and NOTICES opens that group's notice
list, one row per notice with its subject, its sender
and its date; a row opens the notice itself — subject,
sender, date, attachment line, and the body wrapped —
with the body fetched on demand. Still
UNVERIFIED-ON-DEVICE: first run on a Quest.

## The wire

Two requests, one push, one answer — all four halves
already live in the vendored trunk, byte-identical to
linkpoint-base's shapes, so no SEAM entry is owed:

- `GroupNoticesListRequest`, Low 58:
  `Messages.groupNoticesListRequest(agentId, sessionId,
  groupId)` builds a reliable message carrying the group
  id inside AgentData — AgentData (agent + session) + the
  group id, 48 bytes — field-for-field with the base's.
- `GroupNoticesListReply`, Low 59: the trunk's decode
  reads AgentID, the group id, a U8 count, then per notice
  the notice id, the U32 timestamp, the sender name, the
  subject, the attachment flag and the asset type — the
  base's decode reads the same fields in the same order.
- `GroupNoticeRequest`, Low 60: `Messages.groupNoticeRequest
  (agentId, sessionId, noticeId)` builds a reliable
  message carrying the notice id inside AgentData, 48
  bytes — field-for-field with the base's.
- The answer to a GroupNoticeRequest is an instant message
  with dialog 37 (`GROUP_NOTICE_REQUESTED`); a fresh
  notice the grid pushes arrives as an instant message
  with dialog 32 (`GROUP_NOTICE`). The notice's id is the
  IM's session id and its group is the sender id, the
  base's `groupNoticeFromIm` packing (OpenSim's
  CreateGroupNoticeIM): the text is `subject + "|" +
  body`, and the binary bucket — when at least 18 bytes —
  is [has-attachment flag, attachment asset type, group id
  (16 bytes), attachment name (NUL-terminated)]. The
  trunk's `parseGroupNoticePayload` reads exactly that
  shape; where the base takes the sender id as the group
  id, the trunk prefers the bucket's group id — the two
  agree on every notice the grid sends, because the grid
  writes its own group id in both places.

The shell's `RegionConnect.requestGroupNotices` /
`requestGroupNotice` mirror `requestGroupProfile`'s
shape: false — and nothing sent — when not CONNECTED or
with no circuit. The 1:1 log ignores dialogs 32/37 (it
logs dialog 0 only), so a notice never lands in a 1:1
thread; dialogs 33/34 arriving from the grid (the
receipts the grid sends the wearer when a notice
attachment is accepted / declined) go nowhere — the
shell takes no action on a receipt, and the flat viewer
answers those receipts in its own notice flow. Answering
a notice's own attachment is step 58
(docs/M6-NOTICE-ATTACHMENT.md).

## The model

`VrGroupNotices.kt` (pure Kotlin, no Android imports) is
the store, the base's `groupStore` shape: the lists per
group (`noticeLists` — the last GroupNoticesListReply for
that group, wholesale) + the full notices by notice id
(`notices` — deduplicated by id). `withList` replaces a
group's list outright; `withNotice` records a full notice
from its IM — keeping the first copy of an id (the base's
`applyNotice` rule), upserting the summary row when the
group has a list (in place when the row stands,
prepended when the grid pushed a notice the list never
held — a push is the newest, so it leads), and leaving
the list alone for a requested answer to a group with no
list (the list fetch, not the answer, is what builds it).
`latest` is the last notice the grid pushed (dialog 32);
an answer to our own request (dialog 37) is not news, so
it never becomes the latest.

The list is the grid's order, never re-sorted here: the
reply's order stands. The date is the grid's UTC
timestamp as a plain date (`noticeDate`, pure arithmetic
— no locale, no timezone claimed): "2026-12-07", never a
time of day invented from a seconds value. The
attachment line names the item ("ATTACHMENT: Chair
(Object)"), the type alone while the name is unknown
("ATTACHMENT: Object"), or NONE — taking it into
inventory is step 58 (docs/M6-NOTICE-ATTACHMENT.md),
never a silent download.

## The view

The notices view (`VrGroupNoticesPanel.kt`) is a
sub-view of the membership detail, like the membership
view over the group view: the membership view stays open
underneath, and BACK from the list returns to the
detail. The list reuses the IM thread list's layout
(rows at y 48..300, BACK at y 392..436) with PREV / NEXT
flanking BACK in the footer band, the move-folder
picker's paging shape — a notice list can hold up to 255
summaries and nine rows a page cannot hold them all.
The detail is its own layout: SUBJECT, FROM, DATE,
ATTACHMENT, then the body wrapped to five lines with
"..." on the cut (the profile ABOUT shape), BACK on the
form's button rect.

The membership detail's composer row is thirds now
(`MembershipDetailLayout`: ACTIVATE 0.0469..0.3490,
NOTICES 0.3490..0.6511, LEAVE 0.6511..0.9531) — the
profile view's thirds shape from step 53, and the
teleport action row's quarters from step 31. NOTICES
draws plain teal, lit only on hover: opening a view is
not an answer, so no arm and no lit state are owed. The
section-109 detail hit check now pins ACTIVATE at
0.1979, NOTICES at 0.5 and LEAVE at 0.8021 (the old
centred point 0.5 was the gap between halves; there is
no gap on the composer row now, so the null check moved
to the band between the details and the row).

The activity opens the view from the detail's NOTICES
button (`openGroupNotices`): the list is asked for when
the group has none — a group with a list opens straight
onto it — with the request deduped per group
(`noticesListsRequested`, the group-profile discipline:
a send with nowhere to go un-marks the group, so
opening the view again retries it). A row opens the
notice and asks for its body when it has none
(`requestGroupNoticeBody`, deduped per notice); the
detail reads "LOADING..." while the answer is out, never
a body from another notice. A push landing while the
view is open joins the list at once (the pixels provider
reads the live store each frame); a body landing while
its detail is open fills it the same frame. A detail
whose notice left the store falls back to the list, and
a view whose group left the membership falls back to the
detail — never a dead view. A leave confirmed by
LeaveGroupReply closes the notices view with the detail
when the left group was the one showing.

The flat status line names the latest push (" — Group
notice: Dance night (Furries of the Grid)") — the group
named from the membership when it is one, and without a
group name when the membership has not named it yet,
never a UUID. Group notices are never filtered by the
resident mute (step 53's rule, like group invitations):
a notice comes from a group id, never a resident id, so
there is no resident to match.

## What is NOT here

Taking a notice's attachment into inventory landed as
step 58 (docs/M6-NOTICE-ATTACHMENT.md): ACCEPT / DECLINE
on the notice detail, the base's
`respondToGroupNoticeAttachment` shape, the destination
resolved by the legacy type-folder rule. Sending a group
either: the grid's `GroupNotice` send (the notice
composer) is the flat viewer's other half, not this
one. The accept-notices toggle (`SetGroupAcceptNotices`,
Low 370 — whether a group's notices reach the wearer at
all) is separate too, the step-56 doc's named piece.
The notices view shows no badge on the membership
detail: the count is unknown until the list is fetched,
so the button reads plain NOTICES until the list lands.

## Verification

ProbeHarness section 111 (18 checks, harness 1770
total): the UTC date (epoch, two midnights, a
day-boundary); the entry's row / date / attachment
lines (named, type-only, NONE, no invented name); the
store (wholesale list, body join in reply order, first
copy kept, list upsert, latest only for pushes, a
requested answer for a group with no list leaving the
list alone, clear); the paging (nine a page, clamped
past either end); the body wrap (five lines, "..." on
the cut, blank reads "-"); the wire (Low 58 / Low 60,
reliable, 48 bytes — agent + session + id — in order);
the `GroupNoticesListReply` decode field-for-field; the
payload parse (subject|body split, the attachment bucket,
the no-pipe / no-bucket fallbacks); the connect sends
(both requests through a real RegionConnect, and nothing
before connect); the layouts (list rows + footer, detail
BACK only); the renders (empty list vs rows, the detail's
body vs LOADING..., NOTICES teal in the middle third).
Section 109's detail hit check was updated for the
thirds row (ACTIVATE 0.1979, NOTICES 0.5, LEAVE 0.8021);
section 110's render comment now says thirds (its pixel
assertions still hold — 200 and 700 still fall inside
the ACTIVATE / LEAVE thirds).

`hidden_files/verify.sh`: `VrGroupNotices.kt` +
`VrGroupNoticesPanel.kt` added to the PURE list.

The trunk's `GroupNoticeMessage` model carries a stale
comment — "Full notice body received via
`ImprovedInstantMessage` dialog 37/38" — but dialog 38
is `FRIENDSHIP_OFFERED` (LibreMetaverse's
InstantMessageDialog, and the base's own comment at
`ViewerSession` line 1778: "38 alone as
FriendshipOffered"), not a notice. The shell does not
use that model — its notices come from
`parseGroupNoticePayload` — so the trunk stays
byte-identical and the correction lives here, the step-29
/ step-30 discipline: a wrong docstring in the vendored
trunk is noted in the step doc, not patched in the
trunk.
