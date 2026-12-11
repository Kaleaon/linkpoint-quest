# M6 step 242 — filter the Area Search results by their displayed rows

Landed Dec 11, 2026. Remote:
467849a9e62ca19c90a3104f117165a565ffed2c.

## Why this step

The Area Search results (step 143) page nine rows
at a time up to 300 hits, but had no quick narrow:
finding one hit meant paging through all of it, or
re-running the search with different typed
name / owner / description filters. The objects
list got its displayed-row filter in step 221;
this is the same narrow over the result rows.

Geometry is the objects list's, reused directly so
the two lists cannot drift: FILTER in the left
third of the header band (x 0.0469, y 0.6641,
w 0.2812, h 0.0859 — `ObjectsPanelLayout.filterButton`),
the query line narrowed into the right two-thirds
(`ObjectsPanelLayout.countsBand`, x 0.3438,
w 0.6093, clipped to that width so it never draws
over the button). FILTER draws lit (the hover
fill, the objects filter's lit pattern) while a
query stands. No wire, no re-search.

Two readings were decided here. The header line
keeps the search's own count — the unfiltered
total the query found (`NAME "chair" - 20
RESULTS`) — while the title and the status carry
matches against that total (`AREA SEARCH (3/20)`,
`FILTER "mesh": 3 OF 20`), so the line naming the
search never rewrites itself under a narrow. And
an empty page while properties are still in
flight reads `SEARCHING...`, outranking
`NO MATCHES`: more hits may land and match, so
empty is not yet a no-match verdict. `NO MATCHES`
reads only once the search settled, a query
stands, and there were hits to narrow; a search
that found nothing reads `NO OBJECTS FOUND` as
before, filtered or not (the objects list's rule).

Clear semantics were surveyed over every
`areaSearchOpen` / `areaSearchResultsOpen` /
`areaSearchQuery` assignment site. The query
STANDS across an inspector visit (a filtered
result is worked hit by hit, the objects rule)
and while properties are still landing (a hit
whose properties arrive under a standing query
is narrowed the same way). It CLEARS on a new
SEARCH run (`runAreaSearch` — the old result's
narrow never rides the new one), on BACK from
the results to the form, on a fresh form open
(the objects list's SEARCH tap), and wherever
the search closes through `clearAreaSearch` —
the form's BACK to the objects list, chat-panel
close including Exit VR (`closeChatPanel`),
radar close (`closeRadarPanel`), and a fresh
login. There is no separate disconnect site for
the Area Search: disconnect rides the fresh
login and the panel closes, both covered. The
filter state (`areaSearchFilterQuery` / draft /
cursor) is distinct from `areaSearchQuery`, the
search the form sent.

## What landed

- Model in `VrAreaSearch.kt`: `areaSearchFilter`
  / `AreaSearchFilterTap` / `areaSearchFilterApply`
  / `areaSearchFilterStatus`,
  `AREA_SEARCH_FILTER_MAX_LENGTH` 63. Blank is
  the identity, nearest-first order untouched;
  otherwise trimmed, case-insensitive substring
  of the name the row shows, the kind, the hover
  text, the shown distance (`12 m`), or the
  `(HIDDEN)` mark (step 171) — each haystack
  checked alone, never concatenated, so a query
  cannot match across a boundary. The local id
  the row shows and the full id behind it are
  ids, never haystacks; owner and description
  are not row text (they are the search form's
  filters), so neither is a haystack either.
- Panel in `VrAreaSearchPanel.kt`:
  `AreaSearchPanelHit.Filter`, the layout's
  `filterButton` / `countsBand` referencing the
  objects layout's rects directly,
  `resultsHitAt` checking Filter,
  `AreaSearchResultsState` gaining
  `filterQuery` / `matchedCount` / `totalCount`
  (defaults preserving old callers),
  `areaSearchTitle` counting matches while
  filtered with the page after, the empty-state
  precedence above, and FILTER drawn lit while a
  query stands.
- Keyboard field `AREA_SEARCH_FILTER` in
  `LoginFormPixels.kt`: zero rect, label
  `FILTER`, excluded from `formFields` — distinct
  from the search form's three fields, so
  filtering never searches and searching never
  narrows.
- Activity: query / draft / cursor state,
  keyboard draft + cursor getters, DONE applying
  trimmed-and-capped (blank clears) with page
  reset and the status counted against the live
  result, the 63-cap edit handler, FILTER
  dispatch (keyboard with the prompt `TYPE NAME,
  KIND, HOVER TEXT, DISTANCE OR HIDDEN`, or
  clear), and the matches driving rows, page
  count, title counts, PREV / NEXT bounds and
  row-tap dispatch, with the page clamp written
  back in the pixels provider against the
  matches.

## Verification

Harness section 296, 10 checks (3694 total):
matching per field with blank identity and order
kept; distance and HIDDEN matching, ids never
haystacks, no cross-boundary match; tap / apply
/ status; band geometry and hit; zero-rect field
and state defaults; title counts; the
SEARCHING / NO MATCHES / NO OBJECTS FOUND
precedence; FILTER lit pixel; filtered paging;
filtered row-tap slice. Verify exit 0
"M2 verify OK" on run 2 (~26 min; run 1 was cut
by a runtime restart during the Android compile
with section 296 already PASS).

UNVERIFIED-ON-DEVICE until a real Quest runs it.
