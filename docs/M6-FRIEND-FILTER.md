# M6 step 213 — filter the friend-request list by sender, message or state

Step 212 named the remainder: the friend-request and
group-invite lists were the same first-nine shape as
the offer list. This step takes the friend-request
half: the list showed only its first nine requests,
though the log keeps twenty (`FRIEND_MAX_ENTRIES`),
with no paging and no filter — requests ten onward
could not be opened from VR. FILTER + PREV/NEXT
paging land together, mirroring step 212 exactly. No
wire, no re-fetch. The group-invite list remains —
see below.

## What landed

- FILTER / PREV / NEXT in the free band between the
  rows (ending y 0.586) and the footer (y 0.7656),
  in thirds — the offer list's geometry (y 0.625, h
  0.1016, x 0.0469 / 0.3594 / 0.6719, w 0.2812). The
  footer holds SAVE (step 174, bottom-left of BACK)
  and BACK; the band sits clear above both. FILTER
  lit while a query stands, PREV / NEXT dimmed past
  their end. Rects ride `FriendPanelLayout`; the
  shared `hitAt` gains no arm — the activity checks
  them first, before `hitAt`, on the friend-request
  list only, the saveButton discipline. SAVE still
  exports the whole log while a filter stands; its
  dim guard reads the whole log's count, never the
  page.
- The pure-Kotlin model (`VrFriendPanel.kt`):
  `friendFilter(requests, query)` — blank is the
  identity, order untouched; otherwise trimmed,
  case-insensitive substring of the sender display
  name (`fromName`) OR the request message (`text`,
  blank when the grid sent none — a blank message
  matches no non-blank query) OR the answer-state
  word (PENDING / ACCEPTED / DECLINED, the detail's
  STATUS word). Each haystack checked alone, so
  cross-boundary queries match nothing. The state
  words are safe substrings — none sits inside
  another, unlike read/unread (steps 210/211).
  `friendFilterTap` / `friendFilterApply` (63 cap) /
  `friendFilterStatus` (`FILTER "q": N OF M`),
  `friendPageCount/Rows/Up/Down` (nine a page; the
  twenty-deep log pages three deep unfiltered),
  `friendTitle` ("FRIENDS (m/t) (p/n)" filtered).
- The keyboard field is `FRIEND_REQUEST_FILTER` —
  deliberately not `FRIEND_LIST_FILTER`, which is
  step 208's friends-list field; the two never share
  state. Zero form rect, own draft + cursor, label
  FILTER. Prompt "TYPE NAME, MESSAGE OR STATE".
- The activity: filtered list drives page rows, page
  count, listed count and row dispatch; second
  FILTER tap or blank DONE clears, page resets to 0
  on apply/clear; query clears on open, BACK out of
  the list, panel close and fresh login, and STANDS
  across a detail visit (the offer rule, step 212 —
  answering happens in the detail, so a filtered
  queue is worked request by request, page clamped;
  answering drops the row out of a "pending" match).
- Title carries matches against total while filtered
  (`FRIENDS (3/20)`, `(0/20)` at zero); an empty
  match reads "NO MATCHES", never "NO FRIEND
  REQUESTS YET".
- No new wire, no trunk change, no SEAM entry owed.

## What is NOT here

- No editing a standing query in place: a second
  FILTER tap clears, then a fresh query is typed
  (the arms' idiom, as every filter step).
- No filter on the group-invite list — the same
  first-nine shape, the named remainder of the
  filter shape.
- The Asset Blacklist, per-account and persisted,
  only if Joe wants it (step-150 doc).

## Verification

Harness section 267 (6 checks, 3485 total;
`verify.sh` one run, exit 0, "M2 verify OK"): the
filter table (blank/whitespace identity, sender,
trimmed + case-insensitive message, blank-message
sender-only, the three state words each matching
only its own rows, cross-boundary empty, no-match
empty, order kept); tap toggle and DONE apply
(trim, blank-clears, 63 cap, status words); band
rects in the free thirds clear of rows and SAVE/BACK
footer with shared `hitAt` gaining no arm, keyboard
field zero rect and FILTER label; filtered title
counts, NO MATCHES distinct from NO FRIEND REQUESTS
YET, FILTER lit vs unlit; filtered paging and row
resolution walking the matches (twenty requests,
three pages unfiltered); a filtered row opening its
own request, answering dropping it from a "pending"
match. UNVERIFIED-ON-DEVICE until a real Quest runs
it.

Next: the group-invite list is the same first-nine
shape — filter + paging for it is the named
remainder. Still owed: first run on a Quest.

Update (step 214, docs/M6-GROUP-INVITE-FILTER.md):
the group-invite half landed — filter + paging, the
same shape. Every first-nine list now filters and
pages.
