# M6 step 236 — filter the group-search results by their displayed row

Landed Dec 10, 2026. Remote:
bb262d3ace115090f1973f3b981101e590abee6a.

## Why this step

Surveyed the paging panels still lacking FILTER:
chat/IM/group scrollback (one renderer over three
views, bigger), group membership (its list already
filters, step 213), group search, notecard,
people search, and the script queues (head-only).
Group search was the bounded same-shape piece after
place (234) and event (235): a directory answer pages
nine at a time, and narrowing it meant a fresh grid
ask with a typed query. Surveyed the group panel's
geometry on its own terms: rows y 48..300, footer
PREV / BACK / NEXT y 392..436, status y 478 — so the
band at y 340..384 is genuinely free while the list
shows. No wire, no re-ask of the grid. (Named
GROUP-SEARCH-FILTER, not GROUP-FILTER: that doc is
step 211's group session list.)

## What landed

- Geometry: FILTER full width (x 0.0469, y 0.6641,
  w 0.9062, h 0.0859) in the free band between the rows
  (ending y 300) and the footer (y 392). FILTER draws
  lit while a query stands. The panel already had a
  status line; it carries the prompt and the apply line.
- Model in `VrGroupSearch.kt`: `groupSearchFilter` /
  `GroupSearchFilterTap` / `groupSearchFilterApply` /
  `groupSearchFilterStatus` / `groupSearchTitle`,
  mirroring the event filter's shape. Blank is the
  identity, the grid's order untouched; otherwise
  trimmed, case-insensitive substring of the row's
  standing text ("NAME (n members)" — the name or the
  "UNNAMED" fallback, and the member count), so a name
  narrows and "42 members" narrows too. The transient
  marks (" (MEMBER)" / " (JOIN?)" / " (JOINING)") are
  never haystacks — they come and go with the wearer's
  own state, not the grid's answer — and the group id
  is never a haystack. Harness-pinned.
- Keyboard field `GROUP_SEARCH_FILTER` (own draft +
  cursor, zero form rect, label FILTER, prompt
  "TYPE NAME", 63 cap).
- The activity: the filtered results drive page rows,
  page count and matched count (NEXT walks the filtered
  pages; the page clamps against the live matches in the
  pixels provider, and a row tap arms/joins the match
  the panel drew), a second FILTER tap clears and a
  blank DONE clears the same way, page resets to 0 on
  apply/clear, and applying or clearing drops the join
  arm (the page-turn rule). The query STANDS while the
  reply is still out (a filter typed during SEARCHING
  applies to the answer when it lands). It clears on a
  new search and wherever the view closes — BACK, the
  membership list closing, chat-panel close, fresh
  login — through `clearGroupSearch`. Title
  "SEARCH GROUPS (m/t) (p/n)" filtered, prior shape
  unfiltered; an empty match reads "NO MATCHES", never
  the grid's "NO GROUPS FOUND", which stays the
  answered-with-none state. Status `FILTER "q": N OF M`.
  No new wire, no trunk change, so no SEAM entry is owed.

## Verification

ProbeHarness section 290 (8 checks, harness 3641 total):
filter matching (name, member count, UNNAMED fallback,
blank identity, trimmed case-insensitive, order kept,
group id never a haystack); tap toggle + DONE apply
(trimmed, blank-clears, 63 cap, status words); the
free-band geometry with the other hits exact; the
zero-rect FILTER keyboard field; filtered paging with a
tap landing on the match shown; filtered title counts;
NO MATCHES distinct from NO GROUPS FOUND, FILTER lit;
the transient marks never haystacks with the join target
the match shown. verify.sh run 1 exit 0, "M2 verify OK"
(~20.9 min), all eight PASS (an earlier run was stopped
~3 min in to rename the doc reference away from step
211's M6-GROUP-FILTER.md before it could land wrong).
UNVERIFIED-ON-DEVICE until a real Quest runs it.

Next: people search took the same filter as step 237
(docs/M6-PEOPLE-SEARCH-FILTER.md); next M6 piece is
the next run's call, survey first. Still owed: first
run on a Quest; the Asset Blacklist, per-account and
persisted, only if Joe wants it.
