# M6 step 253 — page and filter a place detail by its displayed wrapped lines

Landed Dec 11, 2026. Remote:
b0bd6a8fbd7c413219e2eac00489c0bd8922d2e6.

## Why this step

Survey first: the place detail's four lines
(NAME / FOR SALE / AUCTION / DWELL) each clipped
to the detail area's width, so a long place name
— the grid's own text, unbounded here — lost its
tail with no way to read it. This step wraps the
lines whole, pages them in the detail area's
free height and gives them the event-detail
filter's shape (step 252) over the wrapped
lines. The group powers views and script-
question pick stay passed over (filtering could
hide a granted bit). No wire, no re-ask of the
grid; TELEPORT and BACK are untouched.

## What landed

- Model in `VrPlaceSearch.kt`:
  `placeDetailLines` wraps each of the four
  detail lines whole (explicit breaks wrap as
  breaks); `PLACE_DETAIL_MAX_LINES` 8;
  `placeDetailMaxChars` (the one width definition
  renderer and activity share, from the detail
  area, so counted lines are drawn lines),
  `placeDetailFilter` / `PlaceDetailFilterTap` /
  `placeDetailFilterTap` /
  `placeDetailFilterApply` /
  `placeDetailFilterStatus`,
  `placeDetailPageCount` / `placeDetailPageLines`,
  `placeDetailLabel`, cap 63. Blank is the
  identity, order untouched; otherwise trimmed,
  case-insensitive substring of each displayed
  wrapped line alone, never concatenated — a
  phrase split across a wrap boundary does not
  match. The parcel id is not a detail line,
  never a haystack. The wrap never changes
  under a query.
- Geometry: FILTER / PREV / NEXT ride the band
  under the eight detail lines — y 280..312 at
  the default panel size, between the lines' end
  (y 272) and the TELEPORT band (y 340). FILTER
  x 404..524, PREV x 548..668, NEXT x 692..812
  (the label bands' x geometry); the DETAIL
  label and counts capped left of FILTER. No
  collision with the lines, TELEPORT or BACK.
  Drawn/hit only while a detail stands; FILTER
  lit while a query stands, PREV / NEXT dimmed
  past either end. Label "DETAIL:", "(m/t)"
  while a query stands, then "(p/n)" when the
  text pages. NO MATCHES only while a query
  stands with no matching line.
- Panel: `PlaceSearchPanelHit.DetailFilter/
  DetailPrev/DetailNext`, `detailFilterQuery` +
  `detailPage` state. Matches drive the detail
  pages and PREV/NEXT bounds.
- Keyboard: `PLACE_DETAIL_FILTER` zero-rect,
  label FILTER, prompt TYPE TEXT, 63 cap,
  distinct from PLACE_SEARCH_FILTER and
  PLACE_SEARCH_NAME. Second FILTER tap or blank
  DONE clears + page reset; status
  FILTER "q": N OF M. Page clamp written back
  in the pixels provider.
- Clear semantics: one query for one open
  detail — STANDS across the keyboard
  round-trip, detail paging and a reply
  landing, and CLEARS on BACK to the list, a
  fresh detail open (the same place starts
  whole), the detail's place leaving the answer
  (both the reply tick and the pixels provider),
  a new search and wherever the view closes
  through clearPlaceSearch — so a query typed
  on one place never narrows another's detail.
  All placeSearchDetailId assignment sites were
  surveyed.
- No new wire, no trunk change, so no SEAM entry
  is owed.

## Verification

ProbeHarness section 307 (10 checks, harness 3806
total): matching (blank identity, trimmed
case-insensitive, order kept); no match across a
wrap boundary; tap toggle + DONE apply (trimmed,
blank-clears, 63 cap, status words); labels count
matches then page; FILTER/PREV/NEXT band, no hit
collisions, gated on a detail; zero-rect keyboard
field distinct from PLACE_SEARCH_FILTER and
PLACE_SEARCH_NAME; detail pages whole past the
old width clip incl. explicit breaks; filtered
lines page the matches, wrap unchanged; NO
MATCHES distinct from unfiltered and match;
FILTER lit, PREV dimmed on the first detail page.
verify.sh exit 0, "M2 verify OK" (~15 min) one
run, all ten PASS, warnings pre-existing. Gate
OK, remote tree == local tree
(d6a81759b42656a1117ab152eb56faaf48641cf7),
patch_ref 200, head re-read fresh.
UNVERIFIED-ON-DEVICE until a real Quest runs it.

Next: next M6 piece next run's call, survey first —
the group powers views and script-question pick
stay passed over (filtering could hide a granted
bit). Still owed: first run on a Quest; the Asset
Blacklist, per-account and persisted, only if Joe
wants it.
