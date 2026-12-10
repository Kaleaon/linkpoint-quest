# M6 step 217 — filter the teleport-lure list by sender, message or state

Step 216 filtered the teleport-history picker; the
teleport-lure list was the same first-nine shape
steps 212–214 fixed for offers, friend requests
and group invites — the log keeps twenty
(`LURE_MAX_ENTRIES`) but only the first nine
showed, with no paging at all, so lure ten onward
could not be opened from VR. FILTER + PREV/NEXT
paging land together, mirroring step 214. No
wire, no re-fetch.

## What landed

- FILTER / PREV / NEXT in the free band between
  the rows (ending y 0.586) and the footer
  (y 0.7656), in thirds — y 0.625, h 0.1016,
  x 0.0469 / 0.3594 / 0.6719, w 0.2812, the
  group-invite list's geometry. The lure footer
  holds BACK centred and no SAVE, so the band is
  wholly free, clear of the rows above, BACK
  below, and the status line at y 0.935. FILTER
  lit while a query stands; PREV/NEXT dimmed past
  their end. The rects ride `LurePanelLayout`;
  the shared `hitAt` gains no arm — the activity
  checks the rects first, before `hitAt`, on the
  lure list only, the saveButton discipline.
- The pure-Kotlin model (`VrTeleportLurePanel.kt`):
  `lureFilter(lures, query)` — blank is the
  identity, `listedLures` order untouched;
  otherwise trimmed, case-insensitive substring
  of the sender's display name OR the lure
  message (blank when the grid sent none — a
  blank message matches no non-blank query) OR
  the answer-state word (PENDING / ACCEPTED /
  DECLINED, the detail's STATUS word). Each
  haystack is checked alone, never concatenated,
  so a query cannot match across a boundary. The
  state words are safe as substrings — none of
  PENDING / ACCEPTED / DECLINED sits inside
  another. `lureFilterTap` / `lureFilterApply`
  (63 cap) / `lureFilterStatus`
  (`FILTER "q": N OF M`), `lurePageCount/Rows/
  Up/Down` (nine rows a page, page clamped),
  `lureTitle` ("TELEPORT LURES (m/t) (p/n)"
  filtered; the longest form, "TELEPORT LURES
  (20/20) (3/3)", is 28 characters, inside the
  title's 42-character clip at 1024 wide).
- The keyboard field is `TELEPORT_LURE_FILTER`
  — zero form rect, own draft + cursor, label
  FILTER, distinct from `LURE_MESSAGE` (step 79,
  the offer message). Prompt "TYPE SENDER,
  MESSAGE OR STATE".
- The activity: filtered list drives page rows,
  page count, listed count and row dispatch (a
  filtered row opens its own lure); second FILTER
  tap or blank DONE clears, page resets to 0 on
  apply/clear; query clears on open, BACK out of
  the list, panel close and fresh login, and
  STANDS across a detail visit — answering
  happens in the detail, so a filtered queue is
  worked lure by lure, page clamped; answering
  drops the row out of a "pending" match. An
  empty match reads "NO MATCHES", never "NO
  LURES YET".

No new wire, no trunk change, no SEAM entry
owed. Harness section 271 (6 checks, 3509
total): filter matching sender/message/state
with cross-boundary queries empty and order
kept; tap toggle and DONE apply (trim,
blank-clears, 63 cap, status words); band rects
in the free thirds clear of BACK with the shared
hit test gaining no arm, keyboard field zero
rect and FILTER label; filtered title counts, NO
MATCHES distinct from NO LURES YET, FILTER lit
vs unlit; filtered paging and row resolution
walking the matches (twenty lures, three pages
unfiltered, page clamp both ends); a filtered
row opening its own lure, and answering dropping
it from a pending match.
UNVERIFIED-ON-DEVICE until a real Quest runs it.

Next: the teleport-lure list now filters and
pages. The teleport-request list was the same
first-nine shape (cap 20, nine visible, no
paging) — step 218 filtered it
(docs/M6-TELEPORT-REQUEST-FILTER.md). Still
owed: first run on a Quest; the Asset
Blacklist, per-account and persisted, only if
Joe wants it.
