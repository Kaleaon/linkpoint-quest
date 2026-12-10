# M6 step 218 — filter the teleport-request list by sender, message or state

Step 217 filtered the teleport-lure list; the
teleport-request list was the same first-nine
shape — the log keeps twenty
(`TELEPORT_REQUEST_MAX_ENTRIES`) but only the
first nine showed, with no paging at all, so
request ten onward could not be opened from VR.
FILTER + PREV/NEXT paging land together,
mirroring step 217. No wire, no re-fetch.

## What landed

- FILTER / PREV / NEXT in the free band between
  the rows (ending y 0.586) and the footer
  (y 0.7656), in thirds — y 0.625, h 0.1016,
  x 0.0469 / 0.3594 / 0.6719, w 0.2812, the
  teleport-lure list's geometry. The request
  footer holds BACK centred and no SAVE, so the
  band is wholly free, clear of the rows above,
  BACK below, and the status line at y 0.935.
  FILTER lit while a query stands; PREV/NEXT
  dimmed past their end. The rects ride
  `TeleportRequestPanelLayout`; the shared
  `hitAt` gains no arm — the activity checks the
  rects first, before `hitAt`, on the request
  list only, the saveButton discipline.
- The pure-Kotlin model
  (`VrTeleportRequestPanel.kt`):
  `teleportRequestFilter(requests, query)` —
  blank is the identity, `listedRequests` order
  untouched; otherwise trimmed,
  case-insensitive substring of the sender's
  display name OR the request message (blank
  when the grid sent none — a blank message
  matches no non-blank query) OR the
  answer-state word (PENDING / OFFERED /
  DECLINED, the detail's STATUS word). Each
  haystack is checked alone, never
  concatenated, so a query cannot match across
  a boundary. The state words are safe as
  substrings — none of PENDING / OFFERED /
  DECLINED sits inside another.
  `teleportRequestFilterTap` /
  `teleportRequestFilterApply` (63 cap) /
  `teleportRequestFilterStatus`
  (`FILTER "q": N OF M`),
  `teleportRequestPageCount/Rows/Up/Down` (nine
  rows a page, page clamped),
  `teleportRequestTitle` ("TELEPORT REQUESTS
  (m/t) (p/n)" filtered; the longest form,
  "TELEPORT REQUESTS (20/20) (3/3)", is 31
  characters, inside the title's 42-character
  clip at 1024 wide).
- The keyboard field is `TELEPORT_REQUEST_FILTER`
  — zero form rect, own draft + cursor, label
  FILTER, distinct from `REQUEST_MESSAGE`
  (step 123, the ask message). Prompt "TYPE
  SENDER, MESSAGE OR STATE".
- The activity: filtered list drives page rows,
  page count, listed count and row dispatch (a
  filtered row opens its own request); second
  FILTER tap or blank DONE clears, page resets
  to 0 on apply/clear; query clears on open,
  BACK out of the list, panel close and fresh
  login, and STANDS across a detail visit —
  answering happens in the detail, so a
  filtered queue is worked request by request,
  page clamped; answering drops the row out of
  a "pending" match. An empty match reads "NO
  MATCHES", never "NO REQUESTS YET".

No new wire, no trunk change, no SEAM entry
owed. Harness section 272 (6 checks, 3515
total): filter matching sender/message/state
with cross-boundary queries empty and order
kept; tap toggle and DONE apply (trim,
blank-clears, 63 cap, status words); band rects
in the free thirds clear of BACK with the
shared hit test gaining no arm, keyboard field
zero rect and FILTER label; filtered title
counts, NO MATCHES distinct from NO REQUESTS
YET, FILTER lit vs unlit; filtered paging and
row resolution walking the matches (twenty
requests, three pages unfiltered, page clamp
both ends); a filtered row opening its own
request, and answering dropping it from a
pending match.
UNVERIFIED-ON-DEVICE until a real Quest runs it.

Next: the teleport-request list now filters and
pages. The group-notices list pages already
(nine rows a page) but has no filter — that
landed as step 219 (docs/M6-GROUP-NOTICES-FILTER.md).
Still owed: first run on a Quest; the Asset
Blacklist, per-account and persisted, only if
Joe wants it.
