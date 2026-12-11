# M6 step 252 — page and filter an event detail by its displayed wrapped lines

Landed Dec 11, 2026. Remote:
c2efed77e086988408cecd62dbdce8153444a563.

## Why this step

Survey first: the event detail's four lines
(NAME / DATE / HOST / MATURITY) each clipped to
the detail area's width, so a long event name —
the grid's own text, unbounded here — lost its
tail with no way to read it. This step wraps the
lines whole, pages them in the detail area's
free height and gives them the notice-preview
filter's shape (step 251) over the wrapped
lines. The group powers views and script-
question pick stay passed over (filtering could
hide a granted bit). No wire, no re-ask of the
grid; TELEPORT and BACK are untouched.

## What landed

- Model in `VrEventSearch.kt`:
  `eventDetailLines` wraps each of the four
  detail lines whole (explicit breaks wrap as
  breaks); `EVENT_DETAIL_MAX_LINES` 8;
  `eventDetailMaxChars` (the one width definition
  renderer and activity share, from the detail
  area, so counted lines are drawn lines),
  `eventDetailFilter` / `EventDetailFilterTap` /
  `eventDetailFilterTap` /
  `eventDetailFilterApply` /
  `eventDetailFilterStatus`,
  `eventDetailPageCount` / `eventDetailPageLines`,
  `eventDetailLabel`, cap 63. Blank is the
  identity, order untouched; otherwise trimmed,
  case-insensitive substring of each displayed
  wrapped line alone, never concatenated — a
  phrase split across a wrap boundary does not
  match. The event id and owner id are not
  detail lines, never haystacks. The wrap never
  changes under a query.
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
- Panel: `EventSearchPanelHit.DetailFilter/
  DetailPrev/DetailNext`, `detailFilterQuery` +
  `detailPage` state. Matches drive the detail
  pages and PREV/NEXT bounds.
- Keyboard field `EVENT_DETAIL_FILTER` in
  `LoginFormPixels.kt` (zero rect, label FILTER,
  excluded from formFields, own draft + cursor,
  63 cap, prompt "TYPE TEXT"), distinct from
  EVENT_SEARCH_FILTER (the results list, step
  235) and EVENT_SEARCH_NAME (the search text),
  so the drafts never share state. Second FILTER
  tap or blank DONE clears, page resets to 0 on
  apply/clear; status `FILTER "q": N OF M`.
- Activity: page clamp against the live matches
  writes back in the pixels provider. One query
  for one open detail: it STANDS across the
  keyboard round-trip, detail paging, a reply
  landing and the host name resolving, and
  CLEARS on BACK to the list, a fresh detail open
  (the same event starts whole), the detail's
  event leaving the answer (both the reply tick
  and the pixels provider), a new search and
  wherever the view closes through
  clearEventSearch — so a query typed on one
  event never narrows another's detail. All
  eventSearchDetailId assignment sites were
  surveyed.
- No new wire, no trunk change, so no SEAM entry
  is owed.

## Verification

ProbeHarness section 306 (10 checks, harness 3796
total): matching (blank identity, trimmed
case-insensitive, order kept); no match across a
wrap boundary; tap toggle + DONE apply (trimmed,
blank-clears, 63 cap, status words); labels count
matches then page; FILTER/PREV/NEXT band, no hit
collisions, gated on a detail; zero-rect keyboard
field distinct from EVENT_SEARCH_FILTER and
EVENT_SEARCH_NAME; detail pages whole past the
old width clip incl. explicit breaks; filtered
lines page the matches, wrap unchanged; NO
MATCHES distinct from unfiltered and match;
FILTER lit, PREV dimmed on the first detail page.
verify.sh exit 0, "M2 verify OK" (~35 min) one
run, all ten PASS, warnings pre-existing. Gate
OK, remote tree == local tree
(04a06944091e3c56ba171a527c99b2fe6501df93),
patch_ref 200, head re-read fresh.
UNVERIFIED-ON-DEVICE until a real Quest runs it.

Next: next M6 piece next run's call, survey first —
the group powers views and script-question pick
stay passed over (filtering could hide a granted
bit). Still owed: first run on a Quest; the Asset
Blacklist, per-account and persisted, only if Joe
wants it.
