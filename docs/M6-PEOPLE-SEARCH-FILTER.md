# M6 step 237 — filter the people-search results by their displayed row

Landed Dec 10, 2026. Remote:
f5d8229fbd62491f3e7be71436390620643adb09.

## Why this step

Step 236's named follow-on: people search is the same
directory-answer shape as place (234), event (235) and
group (236) — the grid's answer pages nine at a time,
and narrowing it meant a fresh grid ask with a typed
query. Surveyed the people panel's geometry on its own
terms: rows y 48..300, footer PREV / BACK / NEXT
y 392..436, status y 478 — so the band at y 340..384
is genuinely free while the list shows. No wire, no
re-ask of the grid.

## What landed

- Geometry: FILTER full width (x 0.0469, y 0.6641,
  w 0.9062, h 0.0859) in the free band between the rows
  (ending y 300) and the footer (y 392). FILTER draws
  lit while a query stands. The panel already had a
  status line; it carries the prompt and the apply line.
- Model in `VrPeopleSearch.kt`: `peopleSearchFilter` /
  `PeopleSearchFilterTap` / `peopleSearchFilterApply` /
  `peopleSearchFilterStatus` / `peopleSearchTitle`,
  mirroring the group filter's shape. Blank is the
  identity, the grid's order untouched; otherwise
  trimmed, case-insensitive substring of the row's
  standing text ("NAME (online)" / "NAME (offline)" —
  the name or the "UNNAMED" fallback, and the online
  state the grid sent), so a name narrows and "(online)"
  narrows too. The " (FRIEND)" mark is never a
  haystack: it comes and goes with the wearer's own
  friends list, not the grid's answer. The agent id is
  never a haystack. Order preserved.
- Panel in `VrPeopleSearchPanel.kt`: `Hit.Filter`, the
  free-band rect, filter state fields, NO MATCHES vs
  NO PEOPLE FOUND, lit FILTER, title counts.
- Keyboard field `PEOPLE_SEARCH_FILTER` in
  `LoginFormPixels.kt` (zero rect, own draft + cursor,
  63 cap, prompt "TYPE NAME"); second FILTER tap or
  blank DONE clears, page resets to 0 on apply/clear.
- Activity: filtered results drive rows, page count,
  title counts and row/NEXT dispatch (a row tap opens
  the profile of the match the panel drew, the zero-id
  refusal unchanged); the query STANDS across a profile
  visit and while the reply is still out (a filter
  typed during SEARCHING applies to the answer when it
  lands); it clears on a new search and wherever the
  view closes through `clearPeopleSearch` (BACK, the
  friends list closing, chat-panel close, fresh login).
  Title "SEARCH PEOPLE (m/t) (p/n)" filtered, prior
  shape unfiltered; status `FILTER "q": N OF M`.
  No new wire, no trunk change, so no SEAM entry is owed.

## Verification

ProbeHarness section 291 (8 checks, harness 3649 total):
filter matching (name, online state, UNNAMED fallback,
blank identity, trimmed case-insensitive, order kept,
agent id never a haystack); tap toggle + DONE apply
(trimmed, blank-clears, 63 cap, status words); the
free-band geometry with the other hits exact; the
zero-rect FILTER keyboard field; filtered paging with a
tap landing on the match shown; filtered title counts;
NO MATCHES distinct from NO PEOPLE FOUND, FILTER lit;
the FRIEND mark never a haystack with the profile
target the match shown. verify.sh exit 0, "M2 verify
OK" (~22.9 min), all eight PASS (a first attempt was
killed by a service restart with no result and was
rerun). Warnings pre-existing.
UNVERIFIED-ON-DEVICE until a real Quest runs it.

Next: the notecard reader took the same filter as
step 238 (docs/M6-NOTECARD-FILTER.md); next M6 piece
is the next run's call, survey first. Still owed:
first run on a Quest; the Asset Blacklist, per-account
and persisted, only if Joe wants it.
