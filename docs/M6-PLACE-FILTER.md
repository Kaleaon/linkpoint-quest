# M6 step 234 — filter the place-search results by their displayed row

Landed Dec 10, 2026. Remote:
088f96986fa59508ed5f29b4995eb8e32dc3258b.

## Why this step

Surveyed the remaining unfiltered lists: the search
panels (people / place / event / group) are query-driven,
but place and event also browse (steps 128–129) and a
browse answer arrives unfiltered, paging nine at a time —
narrowing it meant a fresh grid ask with a typed query.
Chat / IM / group scrollback shares one renderer across
three views (a bigger, three-state piece); the
script-dialog and script-question queues show only their
head; saved accounts cap at five rows with no paging.
Place chosen: its browse is the unfiltered answer, and
its panel has a genuinely free band. No wire, no re-ask
of the grid.

## What landed

- Geometry: FILTER full width (x 0.0469, y 0.6641,
  w 0.9062, h 0.0859) in the free band between the rows
  (ending y 300) and the footer (y 392) — the same rect
  the detail's TELEPORT takes, so the two never draw
  together: list view shows FILTER, detail view shows
  TELEPORT. FILTER draws lit while a query stands. The
  panel already had a status line; it carries the prompt
  and the apply line.
- Model in `VrPlaceSearch.kt`: `placeSearchFilter` /
  `PlaceSearchFilterTap` / `placeSearchFilterApply` /
  `placeSearchFilterStatus` / `placeSearchTitle`,
  mirroring the radar filter's shape. Blank is the
  identity, the grid's dwell order untouched; otherwise
  trimmed, case-insensitive substring of exactly what the
  row displays ("NAME (DWELL n)" — the name or the
  "UNNAMED" fallback, and the dwell), so a name narrows
  and "dwell 12" narrows too. The parcel id is never a
  haystack.
- The detail still resolves against the whole answer, so
  a place opened from a filtered list keeps its detail
  even though the list narrowed around it.
  Harness-pinned.
- Keyboard field `PLACE_SEARCH_FILTER` (own draft +
  cursor, zero form rect, label FILTER, prompt
  "TYPE NAME", 63 cap).
- The activity: the filtered results drive page rows,
  page count and matched count (NEXT walks the filtered
  pages; the page clamps against the live matches in the
  pixels provider, and a row tap lands on the match the
  panel drew), a second FILTER tap clears and a blank
  DONE clears the same way, page resets to 0 on
  apply/clear. The query STANDS across a detail visit
  (BACK returns to the filtered list) and while the
  reply is still out (a filter typed during SEARCHING /
  BROWSING applies to the answer when it lands). It
  clears on a new search and wherever the view closes —
  BACK from the list, teleport-view BACK, chat-panel
  close, fresh login / region — through
  `clearPlaceSearch`. Title "SEARCH PLACES (m/t) (p/n)"
  / "BROWSE PLACES (m/t) (p/n)" filtered, prior shape
  unfiltered; an empty match reads "NO MATCHES", never
  the grid's "NO PLACES FOUND", which stays the
  answered-with-none state. Status `FILTER "q": N OF M`.
  No new wire, no trunk change, so no SEAM entry is owed.

## Verification

ProbeHarness section 288 (8 checks, harness 3625 total):
filter matching (name, dwell, UNNAMED fallback, blank
identity, trimmed case-insensitive, order kept, parcel
id never a haystack); tap toggle + DONE apply (trimmed,
blank-clears, 63 cap, status words); the free-band
geometry with TELEPORT keeping the band in detail and
the other hits exact; the zero-rect FILTER keyboard
field; filtered paging with a tap landing on the match
shown; filtered title counts for both verbs; NO MATCHES
distinct from NO PLACES FOUND, FILTER lit; the detail
resolving against the whole answer while the list
narrows. One older hit probe updated: the free band in
list view is FILTER now, not no-hit. verify.sh run 1
exit 1 (one unrelated failure, "connect auto re-enters
on a region crossing"; all eight section-288 PASS), run 2
exit 0, "M2 verify OK" (~21.2 min). UNVERIFIED-ON-DEVICE
until a real Quest runs it.

Next: event search took the same filter as step 235
(docs/M6-EVENT-FILTER.md); next M6 piece is the next
run's call, survey first. Still owed: first run on a Quest;
the Asset Blacklist, per-account and persisted, only if
Joe wants it.
