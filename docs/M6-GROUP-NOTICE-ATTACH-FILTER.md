# M6 step 229 — filter the notice-attachment picker by its displayed label

Step 228 filtered the task destination picker;
the notice-attachment picker already paged
(the open folder's entries, nine a page,
step 62) but had no filter, so finding one
item among many meant paging through all of
it. FILTER lands mirroring steps 226–228,
adapted to this picker's sub-visit: unlike the
folder pickers, a row tap here can descend
into a folder instead of finishing. No wire,
no re-fetch.

## What landed

- The band was wholly free here: the rows end
  at y 0.586 and PREV / BACK / NEXT hold the
  footer at y 0.7656. So FILTER holds the band
  full width (x 0.0469, w 0.9062, y 0.6641,
  h 0.0859), lit while a query stands, like
  the move/copy/task steps.
- The shared-renderer trap, surveyed first:
  this picker's state, renderer and hit test
  (`MoveFolderPanelState` /
  `renderMoveFolderPanelPixels` /
  `MoveFolderPanelLayout.hitAt` /
  `MoveFolderHit`) are shared with the
  move-folder, copy-folder, task destination
  and profile / first-life picture pickers.
  So the filter rides the step-226 gate:
  `MoveFolderPanelState.showFilter` defaults
  off and now only the inventory move, copy,
  task destination and notice-attachment
  pickers set it — with the gate off the
  renderer draws no FILTER, no title counts
  and the mode's own empty text, whatever the
  query fields hold, so the picture modes'
  pixels stay exact (harness-pinned, profile
  and first-life shapes). The shared hit test
  and hit type are untouched, and this picker
  wraps them in its own
  `NoticeAttachFilterPanelLayout` /
  `NoticeAttachFilterHit`: its own FILTER
  rect is checked first and every other hit
  maps from the shared test, so the lists
  still can never drift and the band stays
  no-hit for the picture pickers. The harness
  pins that.
- The pure-Kotlin model
  (`VrGroupNoticeAttachment.kt`):
  `noticeAttachFilter(rows, query)` — blank
  is the identity, listed order untouched;
  otherwise trimmed, case-insensitive
  substring of exactly what the row displays:
  the label — a folder reads "NAME /", an
  item "NAME (TYPE)", so "/" and "(clothing)"
  narrow too. The row id is never a haystack.
  `noticeAttachFilterTap` /
  `noticeAttachFilterApply` (63 cap) /
  `noticeAttachFilterStatus`
  (`FILTER "q": N OF M`), `noticeAttachTitle`
  ("ATTACH ITEM (m/t) (p/n)" filtered —
  matches against the open folder's listed
  entries, page after it; the step-62 shape
  kept unfiltered).
- The keyboard field is
  `NOTICE_ATTACH_FILTER` — zero form rect,
  own draft + cursor, label FILTER. Prompt
  "TYPE ITEM NAME".
- The activity: the filtered list drives page
  rows, page count, matched count and row
  dispatch (a folder row still descends, an
  item row still attaches its own id; NEXT
  walks the filtered pages; the page clamps
  against the live list and writes back), a
  second FILTER tap clears and a blank DONE
  clears the same way, page resets to 0 on
  apply/clear. The sub-visit rule, surveyed
  first: the query narrows the CURRENT
  folder only and CLEARS on descending into
  a folder (in `openNoticeAttachFolder`,
  which also covers the root open) — it was
  typed against the parent's entries, and
  carrying it down would silently hide the
  child's. BACK here closes the picker (there
  is no up-navigation to preserve it across),
  and the query likewise clears on BACK, the
  item pick, panel close, fresh login (both
  blocks) and every path that closes the
  picker (all eight `noticeAttachOpen = false`
  sites, through `clearNoticeAttachFilter`).
  An empty match reads "NO MATCHES", never
  "EMPTY FOLDER", which stays the
  nothing-listed state. No new wire, no trunk
  change, so no SEAM entry is owed.

## Verification

ProbeHarness section 283 (7 checks, harness
3585 total): filter matching (folder/item
labels, "/" and "(type)" narrowing, blank
identity, trimmed case-insensitive, row id
never a haystack, order kept); tap toggle +
DONE apply (trimmed, blank-clears, 63 cap,
status words); full-width band clear of the
rows and the footer with FILTER hits across
it, the shared hit test pinned unchanged
(band no-hit, footer and rows intact),
keyboard field zero rect and FILTER label;
filtered title counts, NO MATCHES distinct
from EMPTY FOLDER; the profile and
first-life picture modes' pixels exact with
the gate off (gate on differing); filtered
paging and row resolution walking the
matches; a filtered row keeping its own id,
folder and item alike. No earlier geometry
check broke — the shared hit test did not
change. UNVERIFIED-ON-DEVICE until a real
Quest runs it.

Next: the profile / first-life picture
pickers this doc named landed as step 230
(docs/M6-PICTURE-PICKER-FILTER.md) — FILTER
in the same free band in both, one shared
model/wrapper with separate query/draft/
cursor and keyboard fields per picker, the
same sub-visit rule (query narrows the
current folder, clears on descent, covering
their Textures/root open), and the CLEAR
PICTURE row filtering by its label like any
row. No unfiltered paging picker sharing the
move-folder shape remains. Still owed: first
run on a Quest; the Asset Blacklist,
per-account and persisted, only if Joe wants
it.
