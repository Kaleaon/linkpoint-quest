# M6 step 235 — filter the event-search results by their displayed row

Landed Dec 10, 2026. Remote:
8c129317225ffe95e9dac874bc1903cddacc1746.

## Why this step

Step 234's named same-shape follow-on. Event search
also browses (step 128) and a browse answer arrives
unfiltered, paging nine at a time — narrowing it meant
a fresh grid ask with a typed query. Surveyed the event
panel's geometry on its own terms rather than assuming
place transfers: rows y 48..300, footer y 392..436,
status y 478, and the detail's four lines
(NAME / DATE / HOST / MATURITY) in y 48..300 with
TELEPORT (step 121) in the band between — so the band
at y 340..384 is genuinely free while the list shows,
exactly as on the place panel. No wire, no re-ask of
the grid.

## What landed

- Geometry: FILTER full width (x 0.0469, y 0.6641,
  w 0.9062, h 0.0859) in the free band between the rows
  (ending y 300) and the footer (y 392) — the same rect
  the detail's TELEPORT takes, so the two never draw
  together: list view shows FILTER, detail view shows
  TELEPORT. FILTER draws lit while a query stands. The
  panel already had a status line; it carries the prompt
  and the apply line.
- Model in `VrEventSearch.kt`: `eventSearchFilter` /
  `EventSearchFilterTap` / `eventSearchFilterApply` /
  `eventSearchFilterStatus` / `eventSearchTitle`,
  mirroring the place filter's shape. Blank is the
  identity, the grid's order untouched; otherwise
  trimmed, case-insensitive substring of exactly what the
  row displays ("NAME (date)" — the name or the
  "UNNAMED" fallback, and the grid's date string
  verbatim), so a name narrows and "dec 8" narrows too.
  The event id and the owner id are never haystacks.
- The detail still resolves against the whole answer, so
  an event opened from a filtered list keeps its detail
  even though the list narrowed around it.
  Harness-pinned.
- Keyboard field `EVENT_SEARCH_FILTER` (own draft +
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
  `clearEventSearch`. Title "SEARCH EVENTS (m/t) (p/n)"
  / "BROWSE EVENTS (m/t) (p/n)" filtered, prior shape
  unfiltered; an empty match reads "NO MATCHES", never
  the grid's "NO EVENTS FOUND", which stays the
  answered-with-none state. Status `FILTER "q": N OF M`.
  No new wire, no trunk change, so no SEAM entry is owed.

## Verification

ProbeHarness section 289 (8 checks, harness 3633 total):
filter matching (name, date, UNNAMED fallback, blank
identity, trimmed case-insensitive, order kept, event
id and owner id never haystacks); tap toggle + DONE
apply (trimmed, blank-clears, 63 cap, status words);
the free-band geometry with TELEPORT keeping the band
in detail and the other hits exact; the zero-rect
FILTER keyboard field; filtered paging with a tap
landing on the match shown; filtered title counts for
both verbs; NO MATCHES distinct from NO EVENTS FOUND,
FILTER lit; the detail resolving against the whole
answer while the list narrows. One older hit probe
updated: the free band in list view is FILTER now, not
no-hit. verify.sh run 1 exit 1 (one unrelated failure,
"connect falls back to GetMesh when GetMesh2 is
absent"; all eight section-289 PASS), run 2 exit 0,
"M2 verify OK" (~20.0 min). UNVERIFIED-ON-DEVICE
until a real Quest runs it.

Next: group search took the same filter as step 236
(docs/M6-GROUP-SEARCH-FILTER.md); next M6 piece is
the next run's call, survey first. Still owed: first
run on a Quest; the Asset
Blacklist, per-account and persisted, only if Joe
wants it.
